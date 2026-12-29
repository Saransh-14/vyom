import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import vyomc.AstPrinter;
import vyomc.Expr;
import vyomc.Lexer;
import vyomc.LexerError;
import vyomc.LexerResult;
import vyomc.ParseError;
import vyomc.ParseResult;
import vyomc.Parser;
import vyomc.Program;
import vyomc.Stmt;

public class ParserTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws IOException {
        // Inspection mode: java -cp out ParserTest path/to/file.vym
        if (args.length == 1) {
            dumpFile(Path.of(args[0]));
            return;
        }

        testPrecedenceAndAssociativity();
        testCallsAndVoidRules();
        testStatementsAndElseIf();
        testLiteralsAndOverflow();
        testCollectAndContinue();
        testFixtures();

        System.out.println("\nResults: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void dumpFile(Path path) throws IOException {
        String source = Files.readString(path);
        LexerResult lexRes = new Lexer(source).tokenize();
        if (!lexRes.err().isEmpty()) {
            System.out.println("=== Lexer Errors (" + lexRes.err().size() + ") ===");
            for (LexerError e : lexRes.err()) {
                System.out.println("  " + e);
            }
        }
        ParseResult parseRes = new Parser(lexRes.tokens()).parse();
        System.out.println("=== AST ===");
        System.out.print(new AstPrinter().print(parseRes.program()));
        System.out.println("=== Parse Errors (" + parseRes.err().size() + ") ===");
        for (ParseError e : parseRes.err()) {
            System.out.println("  " + e);
        }
    }

    private static ParseResult parse(String source) {
        LexerResult lexRes = new Lexer(source).tokenize();
        if (!lexRes.err().isEmpty()) {
            fail("unexpected lexer errors for input: " + lexRes.err());
        }
        return new Parser(lexRes.tokens()).parse();
    }

    private static String exprAst(String exprSource) {
        ParseResult res = parse("proc t() -> void { print(" + exprSource + "); }");
        if (!res.err().isEmpty() || res.program().functions().isEmpty()) {
            return "<PARSE_ERROR: " + res.err() + ">";
        }
        Stmt.Print p = (Stmt.Print) res.program().functions().get(0).body().statements().get(0);
        return new AstPrinter().printExpr(p.expression());
    }

    private static void testPrecedenceAndAssociativity() {
        check("precedence: 2 + 3 * 4", exprAst("2 + 3 * 4").equals("(+ 2 (* 3 4))"));
        check("grouping: (2 + 3) * 4", exprAst("(2 + 3) * 4").equals("(* (+ 2 3) 4)"));
        check("left-assoc: 10 - 3 - 2", exprAst("10 - 3 - 2").equals("(- (- 10 3) 2)"));
        check("right-assoc unary: !!flag", exprAst("!!flag").equals("(! (! flag))"));
        check("logic precedence: a == b && c < d || e",
            exprAst("a == b && c < d || e").equals("(|| (&& (== a b) (< c d)) e)"));
    }

    private static void testCallsAndVoidRules() {
        ParseResult valid = parse("""
            proc add(int a, int b) -> int {
                return a + b;
            }
            proc empty() -> void {
                add(1, 2);
                empty();
                return;
            }
            """);
        check("calls & void return: 0 errors", valid.err().isEmpty());
        check("calls & void return: 2 functions", valid.program().functions().size() == 2);
        Program.FuncDecl addFn = valid.program().functions().get(0);
        check("add has 2 params", addFn.params().size() == 2);
        Stmt.Return retVoid = (Stmt.Return) valid.program().functions().get(1).body().statements().get(2);
        check("void return has null value", retVoid.value() == null);

        ParseResult trailingComma = parse("proc f() -> void { foo(1, ); }");
        check("trailing comma: 1 error", trailingComma.err().size() == 1);

        ParseResult voidParam = parse("proc bad(void a) -> int { return 0; }");
        check("void param rejected",
            !voidParam.err().isEmpty()
            && voidParam.err().get(0).message().contains("Expected parameter type"));
    }

    private static void testStatementsAndElseIf() {
        ParseResult assignVsExpr = parse("""
            proc f() -> void {
                int x;
                x = 5;
                x == 5;
            }
            """);
        check("assign vs exprStmt: 0 errors", assignVsExpr.err().isEmpty());
        var stmts = assignVsExpr.program().functions().get(0).body().statements();
        check("uninit VarDecl has null initializer",
            stmts.get(0) instanceof Stmt.VarDecl v && v.initializer() == null);
        check("'=' parses as Stmt.Assign", stmts.get(1) instanceof Stmt.Assign);
        check("'==' parses as Stmt.Expression", stmts.get(2) instanceof Stmt.Expression);

        ParseResult elseIf = parse("""
            proc f() -> void {
                if (a) { print(1); } else if (b) { print(2); } else { print(3); }
            }
            """);
        check("if/else if/else: 0 errors", elseIf.err().isEmpty());
        Stmt.If topIf = (Stmt.If) elseIf.program().functions().get(0).body().statements().get(0);
        check("else if is nested Stmt.If", topIf.elseBranch() instanceof Stmt.If);
        Stmt.If innerIf = (Stmt.If) topIf.elseBranch();
        check("final else is Stmt.Block", innerIf.elseBranch() instanceof Stmt.Block);
    }

    private static void testLiteralsAndOverflow() {
        ParseResult lits = parse("""
            proc t() -> void {
                int n = 42;
                bool f = true;
                bool g = false;
                char c = '\\n';
                string s = "hi\\n";
            }
            """);
        check("literals: 0 errors", lits.err().isEmpty());
        var stmts = lits.program().functions().get(0).body().statements();
        check("int literal decoded to 42L",
            ((Stmt.VarDecl) stmts.get(0)).initializer() instanceof Expr.IntLiteral i && i.value() == 42L);
        check("bool true decoded",
            ((Stmt.VarDecl) stmts.get(1)).initializer() instanceof Expr.BoolLiteral b && b.value());
        check("bool false decoded",
            ((Stmt.VarDecl) stmts.get(2)).initializer() instanceof Expr.BoolLiteral b && !b.value());
        check("char escape decoded to newline",
            ((Stmt.VarDecl) stmts.get(3)).initializer() instanceof Expr.CharLiteral c && c.value() == '\n');
        check("string escape decoded to hi+newline",
            ((Stmt.VarDecl) stmts.get(4)).initializer() instanceof Expr.StringLiteral s && s.value().equals("hi\n"));

        ParseResult overflow = parse("proc t() -> void { int big = 99999999999999999999999; }");
        check("64-bit overflow rejected",
            overflow.err().size() == 1
            && overflow.err().get(0).message().contains("64-bit signed range"));
    }

    private static void testCollectAndContinue() {
        ParseResult res = parse("""
            proc broken1() -> int {
                int a = 1
                return a;
            }
            proc broken2() -> int {
                int b = 2
                return b;
            }
            proc ok() -> int {
                return 42;
            }
            """);
        check("collect-and-continue: 2 errors", res.err().size() == 2);
        check("collect-and-continue: all 3 funcs recovered", res.program().functions().size() == 3);
    }

    private static void testFixtures() throws IOException {
        ParseResult basics = parse(Files.readString(Path.of("examples/valid/basics.vym")));
        check("fixture basics.vym: 0 parser errors", basics.err().isEmpty());
        check("fixture basics.vym: has functions", !basics.program().functions().isEmpty());

        ParseResult loops = parse(Files.readString(Path.of("examples/valid/loops.vym")));
        check("fixture loops.vym: 0 parser errors", loops.err().isEmpty());
        check("fixture loops.vym: has functions", !loops.program().functions().isEmpty());

        ParseResult missingSemi = parse(Files.readString(Path.of("examples/invalid/missing_semicolon.vym")));
        check("fixture missing_semicolon.vym: 1 parser error", missingSemi.err().size() == 1);
        check("fixture missing_semicolon.vym: reports missing ';' after '10' at 2:15",
            missingSemi.err().size() == 1
            && missingSemi.err().get(0).line() == 2
            && missingSemi.err().get(0).column() == 15
            && missingSemi.err().get(0).message().contains("Expected ';'")
            && missingSemi.err().get(0).message().contains("after '10'"));
        var msStmts = missingSemi.program().functions().get(0).body().statements();
        check("fixture missing_semicolon.vym: keeps VarDecl and Return in AST",
            msStmts.size() == 2
            && msStmts.get(0) instanceof Stmt.VarDecl
            && msStmts.get(1) instanceof Stmt.Return);
    }

    private static void check(String label, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS: " + label);
        } else {
            failed++;
            System.out.println("FAIL: " + label);
        }
    }

    private static void fail(String label) {
        failed++;
        System.out.println("FAIL: " + label);
    }
}
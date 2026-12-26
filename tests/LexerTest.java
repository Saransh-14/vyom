import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import vyomc.Lexer;
import vyomc.LexerError;
import vyomc.LexerResult;
import vyomc.Token;
import vyomc.TokenType;

public class LexerTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws IOException {
        // Inspection mode: java -cp out LexerTest path/to/file.vym
        if (args.length == 1) {
            dumpFile(Path.of(args[0]));
            return;
        }

        testComments();
        testKeywordsAndIdentifiers();
        testOperatorsAndInvalidSymbols();
        testStringsAndEscapes();
        testChars();
        testCollectAndContinue();
        testLineAndColumnAfterComment();
        testFixtures();

        System.out.println("\nResults: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void dumpFile(Path path) throws IOException {
        String source = Files.readString(path);
        LexerResult result = new Lexer(source).tokenize();
        System.out.println("=== Tokens (" + result.tokens().size() + ") ===");
        for (Token t : result.tokens()) {
            System.out.println("  " + t);
        }
        System.out.println("=== Errors (" + result.err().size() + ") ===");
        for (LexerError e : result.err()) {
            System.out.println("  " + e);
        }
    }

    private static void testComments() {
        LexerResult eofComment = new Lexer("~~ comment with no newline").tokenize();
        check("line comment at EOF: 0 errors", eofComment.err().isEmpty());
        assertTypes("line comment at EOF: tokens", eofComment.tokens(), TokenType.EOF);

        LexerResult flatBlock = new Lexer("$~ ~~$ +").tokenize();
        check("flat block comment: 0 errors", flatBlock.err().isEmpty());
        assertTypes("flat block comment: tokens", flatBlock.tokens(), TokenType.PLUS, TokenType.EOF);
    }

    private static void testKeywordsAndIdentifiers() {
        LexerResult res = new Lexer("proc procName Proc bool 123xyz").tokenize();
        check("keywords/idents: 0 errors", res.err().isEmpty());
        assertTypes(
            "keywords/idents: types",
            res.tokens(),
            TokenType.PROC,
            TokenType.IDENT,
            TokenType.IDENT,
            TokenType.BOOLEAN,
            TokenType.INT_LITERAL,
            TokenType.IDENT,
            TokenType.EOF
        );
    }

    private static void testOperatorsAndInvalidSymbols() {
        LexerResult valid = new Lexer("-> - == = != ! <= < >= > && ||").tokenize();
        check("valid operators: 0 errors", valid.err().isEmpty());
        assertTypes(
            "valid operators: types",
            valid.tokens(),
            TokenType.ARROW, TokenType.MINUS,
            TokenType.EQUAL_EQUAL, TokenType.EQUAL,
            TokenType.BANG_EQUAL, TokenType.BANG,
            TokenType.LESS_EQUAL, TokenType.LESS,
            TokenType.GREATER_EQUAL, TokenType.GREATER,
            TokenType.AND_AND, TokenType.OR_OR,
            TokenType.EOF
        );

        LexerResult invalid = new Lexer("& | ~ $ @").tokenize();
        check("invalid symbols: 5 errors", invalid.err().size() == 5);
        assertTypes("invalid symbols: only EOF emitted", invalid.tokens(), TokenType.EOF);
    }

    private static void testStringsAndEscapes() {
        String input = "\"hi\\n\" \"say \\\"hi\\\"\" \"hi\\q\" \"unclosed\nint";
        LexerResult res = new Lexer(input).tokenize();
        assertTypes(
            "strings: types",
            res.tokens(),
            TokenType.STRING_LITERAL,
            TokenType.STRING_LITERAL,
            TokenType.STRING_LITERAL,
            TokenType.INT,
            TokenType.EOF
        );
        check("strings: 2 errors", res.err().size() == 2);
        check("strings: invalid escape error", res.err().get(0).message().contains("Invalid escape sequence"));
        check("strings: unterminated error", res.err().get(1).message().contains("Unterminated string literal"));
        Token intTok = res.tokens().get(3);
        check("strings: recovery keeps line=2, col=1", intTok.line() == 2 && intTok.column() == 1);
    }

    private static void testChars() {
        String input = "'a' '\\n' '\\'' '' 'ab' 'a\n+";
        LexerResult res = new Lexer(input).tokenize();
        assertTypes(
            "chars: types",
            res.tokens(),
            TokenType.CHAR_LITERAL,
            TokenType.CHAR_LITERAL,
            TokenType.CHAR_LITERAL,
            TokenType.PLUS,
            TokenType.EOF
        );
        check("chars: 3 errors", res.err().size() == 3);
        // System.out.println(res.err().size());
        check("chars: empty error", res.err().get(0).message().contains("Empty character literal"));
        // System.out.println(res.err().get(0));
        check("chars: multi-char error", res.err().get(1).message().contains("single character"));
        // System.out.println(res.err().get(1));
        check("chars: unterminated error", res.err().get(2).message().contains("Unterminated character literal"));
        // System.out.println(res.err().get(2));
    }

    private static void testCollectAndContinue() {
        LexerResult res = new Lexer("int x = 10 @ 2 # 3;").tokenize();
        check("collect-and-continue: 2 errors", res.err().size() == 2);
        assertTypes(
            "collect-and-continue: remaining tokens intact",
            res.tokens(),
            TokenType.INT,
            TokenType.IDENT,
            TokenType.EQUAL,
            TokenType.INT_LITERAL,
            TokenType.INT_LITERAL,
            TokenType.INT_LITERAL,
            TokenType.SEMICOLON,
            TokenType.EOF
        );
    }

    private static void testLineAndColumnAfterComment() {
        LexerResult res = new Lexer("~~ comment\n  proc").tokenize();
        check("line/col after comment: 0 errors", res.err().isEmpty());
        Token procTok = res.tokens().get(0);
        check("line/col after comment: proc at 2:3", procTok.line() == 2 && procTok.column() == 3);
    }

    private static void testFixtures() throws IOException {
        LexerResult basics = new Lexer(Files.readString(Path.of("examples/valid/basics.vym"))).tokenize();
        check("fixture basics.vym: 0 errors", basics.err().isEmpty());
        boolean hasBool = basics.tokens().stream()
            .anyMatch(t -> t.type() == TokenType.BOOLEAN && t.lexeme().equals("bool"));
        check("fixture basics.vym: 'bool' tokenized as BOOLEAN", hasBool);
        boolean hasCommentString = basics.tokens().stream()
            .anyMatch(t -> t.type() == TokenType.STRING_LITERAL && t.lexeme().equals("\"~~ not a comment\\n\""));
        check("fixture basics.vym: comment marker inside string kept intact", hasCommentString);

        LexerResult loops = new Lexer(Files.readString(Path.of("examples/valid/loops.vym"))).tokenize();
        check("fixture loops.vym: 0 errors", loops.err().isEmpty());

        LexerResult illegal = new Lexer(Files.readString(Path.of("examples/invalid/illegal_char.vym"))).tokenize();
        check("fixture illegal_char.vym: 1 error", illegal.err().size() == 1);
        check("fixture illegal_char.vym: error at line 2 col 16",
            illegal.err().get(0).line() == 2 && illegal.err().get(0).column() == 16);

        LexerResult unclosed = new Lexer(Files.readString(Path.of("examples/invalid/unclosed_comment.vym"))).tokenize();
        check("fixture unclosed_comment.vym: 1 error", unclosed.err().size() == 1);
        check("fixture unclosed_comment.vym: error at line 1 col 1",
            unclosed.err().get(0).line() == 1 && unclosed.err().get(0).column() == 1);

        LexerResult missingSemi = new Lexer(Files.readString(Path.of("examples/invalid/missing_semicolon.vym"))).tokenize();
        check("fixture missing_semicolon.vym: 0 lexer errors", missingSemi.err().isEmpty());
    }

    private static void assertTypes(String label, List<Token> tokens, TokenType... expected) {
        if (tokens.size() != expected.length) {
            fail(label + " (expected " + expected.length + " tokens, got " + tokens.size() + ": " + tokens + ")");
            return;
        }
        for (int i = 0; i < expected.length; i++) {
            if (tokens.get(i).type() != expected[i]) {
                fail(label + " at index " + i + " (expected " + expected[i] + ", got " + tokens.get(i).type() + ")");
                return;
            }
        }
        pass(label);
    }

    private static void check(String label, boolean condition) {
        if (condition) {
            pass(label);
        } else {
            fail(label);
        }
    }

    private static void pass(String label) {
        passed++;
        System.out.println("PASS: " + label);
    }

    private static void fail(String label) {
        failed++;
        System.out.println("FAIL: " + label);
    }
}
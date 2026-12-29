package vyomc;

public class AstPrinter {

    public String print(Program program){
        StringBuilder sb = new StringBuilder();

        for (Program.FuncDecl fn : program.functions()){
            sb.append("Function ").append(fn.name().lexeme()).append("(");
            for (int i=0; i<fn.params().size(); i++){
                Program.Param p = fn.params().get(i);
                if (i>0) sb.append(',');
                sb.append(p.type().lexeme()).append(" ").append(p.name().lexeme());
            }
            sb.append(") -> ").append(fn.returnType().lexeme()).append("\n");
            printBlock(fn.body(), 1, sb);
        }

        return sb.toString();
    }

    public String printExpr(Expr expr){
        return switch(expr){
            case Expr.Binary b -> "("+b.operator().lexeme()+" "+printExpr(b.left())+" "+printExpr(b.right())+")";
            case Expr.Unary u -> "("+u.operator().lexeme()+" "+printExpr(u.operand())+")";
            case Expr.Call c -> formatCall(c);
            case Expr.Variable v -> v.name().lexeme();
            case Expr.IntLiteral i -> Long.toString(i.value());
            case Expr.BoolLiteral bl -> Boolean.toString(bl.value());
            case Expr.CharLiteral cl -> "'" + escapeChar(cl.value()) + "'";
            case Expr.StringLiteral sl -> "\""+ escapeString(sl.value())+"\"";
        };
    }

    private void printBlock(Stmt.Block block, int indent, StringBuilder sb){
        for (Stmt stmt: block.statements()){
            printStmt(stmt, indent, sb);
        }
    }

    private void printStmt(Stmt stmt, int indent, StringBuilder sb){
        String pad = " ".repeat(indent);
        switch (stmt){
            case Stmt.Block b -> {
                sb.append(pad).append("block\n");
                printBlock(b, indent+1, sb);
            }
            case Stmt.VarDecl v -> {
                sb.append(pad).append("VarDecl ").append(v.type().lexeme()).append(" ").append(v.name().lexeme());
                if (v.initializer()!=null){
                    sb.append(" = ").append(printExpr(v.initializer()));
                }
                sb.append("\n");
            }
            case Stmt.Assign a -> {
                sb.append(pad).append("Assign ").append(a.name().lexeme()).append(" ").append(" = ").append(printExpr(a.value())).append("\n");
            }
            case Stmt.If i -> {
                sb.append(pad).append("If ").append(printExpr(i.condition())).append("\n");
                sb.append(pad).append("Then\n");
                printBlock(i.thenBranch(), indent + 2, sb);
                if (i.elseBranch() != null) {
                    sb.append(pad).append("  Else\n");
                    if (i.elseBranch() instanceof Stmt.Block elseBlock) {
                        printBlock(elseBlock, indent + 2, sb);
                    } else {
                        printStmt(i.elseBranch(), indent + 2, sb);
                    }
                }
            }
            case Stmt.While w -> {
                sb.append(pad).append("While ").append(printExpr(w.condition())).append("\n");
                printBlock(w.body(), indent + 1, sb);
            }
            case Stmt.Print p -> sb.append(pad).append("Print ")
                .append(printExpr(p.expression())).append("\n");
            case Stmt.Return r -> {
                sb.append(pad).append("Return");
                if (r.value() != null) {
                    sb.append(" ").append(printExpr(r.value()));
                }
                sb.append("\n");
            }
            case Stmt.Break b -> sb.append(pad).append("Break\n");
            case Stmt.Continue c -> sb.append(pad).append("Continue\n");
            case Stmt.Expression e -> sb.append(pad).append("ExprStmt ")
                .append(printExpr(e.expression())).append("\n");
        }
    }

    private String formatCall(Expr.Call call) {
        StringBuilder sb = new StringBuilder("(call ").append(call.callee().lexeme());
        for (Expr arg : call.arguments()) {
            sb.append(" ").append(printExpr(arg));
        }
        sb.append(")");
        return sb.toString();
    }

    private String escapeChar(char c) {
        return switch (c) {
            case '\n' -> "\\n";
            case '\t' -> "\\t";
            case '\\' -> "\\\\";
            case '\'' -> "\\'";
            default -> String.valueOf(c);
        };
    }

    private String escapeString(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\n' -> sb.append("\\n");
                case '\t' -> sb.append("\\t");
                case '\\' -> sb.append("\\\\");
                case '"' -> sb.append("\\\"");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

}

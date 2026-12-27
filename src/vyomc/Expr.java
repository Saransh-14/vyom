package vyomc;

import java.util.List;

public sealed interface Expr permits
Expr.Binary,
Expr.Unary,
Expr.Call,
Expr.Variable,
Expr.IntLiteral,
Expr.BoolLiteral,
Expr.CharLiteral,
Expr.StringLiteral {

record Binary (Expr left, Token operator, Expr right) implements Expr{}

record Unary (Token operator, Expr operand) implements Expr{}

record Call (Token callee, List<Expr> arguments) implements Expr{}

record Variable (Token name) implements Expr{}

record IntLiteral (Token token, long value) implements Expr{}

record BoolLiteral (Token token, boolean value) implements Expr{}

record CharLiteral (Token token, char value) implements Expr{}

record StringLiteral (Token token, String value) implements Expr{}
}

package vyomc;

import java.util.List;

public sealed interface Stmt permits
Stmt.Block,
Stmt.VarDecl,
Stmt.Assign,
Stmt.If,
Stmt.While,
Stmt.Print,
Stmt.Return,
Stmt.Break,
Stmt.Continue,
Stmt.Expression {

record Block(List<Stmt> statements) implements Stmt{}

record VarDecl(Token type, Token name, Expr initializer) implements Stmt{}

record Assign (Token name, Expr value) implements Stmt{}

record If (Token keyword, Expr condition, Block thenBranch, Stmt elseBranch) implements Stmt{}

record While (Token keyword, Expr condition, Block body) implements Stmt{}

record Print(Token keyword, Expr expression) implements Stmt{}

record Return (Token keyword, Expr value) implements Stmt{}

record Break (Token keyword) implements Stmt{}

record Continue (Token keyword) implements Stmt{}

record Expression (Expr expression) implements Stmt{}
}

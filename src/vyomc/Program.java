package vyomc;

import java.util.List;

public record Program (List<FuncDecl> functions){

    public record FuncDecl(
    Token name,
    List<Param> params,
    Token returnType,
    Stmt.Block body
    ){}

    public record Param(
    Token type,
    Token name
    ){}
}

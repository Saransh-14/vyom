package vyomc;
import java.util.List;

public record SemanticResult(
    Program program,
    List<SemanticError> err
){}

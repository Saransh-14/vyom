package vyomc;

import java.util.List;

public record LexerResult(
List<Token> tokens,
List<LexerError> err){}

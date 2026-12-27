package vyomc;

import java.util.List;

public record ParseResult (
    Program program,
    List<ParseError> err
){}

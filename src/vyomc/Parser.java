package vyomc;


import java.util.ArrayList;
import java.util.List;


public class Parser {
    
    private static final class ParseException extends RuntimeException{}

    private final List<Token> tokens;
    private final List<ParseError> err = new ArrayList<>();
    private int current = 0;

    public Parser (List<Token> tokens){
        this.tokens = tokens;
    }

    //main parse function
    public ParseResult parse(){
        List<Program.FuncDecl> functions = new ArrayList<>();

        while (!isAtEnd()){
            advance();
        }

        return new ParseResult(new Program(functions), err);
    }

    //used to check if the current pointer reached its end or not
    private boolean isAtEnd(){
        return peek().type() == TokenType.EOF;
    }

    //returns the value of current token
    private Token peek(){
        return tokens.get(current);
    }

    private Token previous(){
        return tokens.get(current-1);
    }

    //used to progress forward in the process of parsing the code
    private Token advance(){
        if (!isAtEnd()){
            current++; return previous();
        }
        return peek();
    }

    //checks if the given token matches the input token
    private boolean check(TokenType type){
        if (isAtEnd()) return false;
        return peek().type() == type;
    }

    //checks if the given token match any of the tokens in the list and if does then consume it
    private boolean match(TokenType... types){
        for (TokenType type: types){
            if (check(type)){
                advance();
                return true;
            }
        }
        return false;
    }


    //it is used to consume the current token
    private Token consume(TokenType type, String message){
        if (check(type)){
            return advance();
        }
        throw error(peek(), message);
    }


    //used to throw internal errors
    private ParseException error(Token token, String message){
        String where = (token.type()==TokenType.EOF) ? "at end: " : "at '" + token.lexeme() + "': ";
        err.add(new ParseError(where + message, token.line(), token.column()));
        return new ParseException();
    }

    //used to restore the cursor when the curson is in an unsafe spot
    private void synchronize(){
        advance();
        while (!isAtEnd()){
            if (previous().type() == TokenType.SEMICOLON){
                return;
            }
            switch (peek().type()) {
                case PROC, INT, BOOLEAN, CHAR, STRING, VOID,
                     IF, WHILE, PRINT, RETURN, BREAK, CONTINUE,
                     RBRACE -> {
                    return;
                }
                default -> advance();
            }
        }
    }

}

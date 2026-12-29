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
            try{
                functions.add(parseFunction());
            }catch (ParseException e){
                synchronize();
            }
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

    //checks if the given token matches the input token without incrementing the current pointer
    private boolean check(TokenType type){
        if (isAtEnd()) return false;
        return peek().type() == type;
    }

    private boolean checkNext(TokenType type){
        if (current+1>=tokens.size()){
            return false;
        }
        return tokens.get(current+1).type()==type;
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

    private void consumeSemicolon(String message) {
        if (match(TokenType.SEMICOLON)) {
            return;
        }
        Token prev = previous();
        int col = prev.column() + prev.lexeme().length();
        err.add(new ParseError("after '" + prev.lexeme() + "': " + message, prev.line(), col));

        // Agar next token pehle se naye statement ya block end ka starter hai,
        // toh throw mat karo — warna synchronize() agla valid statement khaa jayega.
        if (isStatementBoundary()) {
            return;
        }
        throw new ParseException();
    }

    private boolean isStatementBoundary() {
        return switch (peek().type()) {
            case INT, BOOLEAN, CHAR, STRING,
                 IF, WHILE, PRINT, RETURN, BREAK, CONTINUE,
                 RBRACE, EOF -> true;
            case IDENT -> checkNext(TokenType.EQUAL);
            default -> false;
        };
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

    // ================= Expressions (Precedence: lowest -> highest) =================

    private Expr parseExpression(){
        return parseLogicalOr();
    }

    private Expr parseLogicalOr(){
        Expr expr = parseLogicalAnd();

        while(match(TokenType.OR_OR)){
            Token op = previous();
            Expr right = parseLogicalAnd();
            expr = new Expr.Binary(expr, op, right);
        }
        return expr;
    }

    private Expr parseLogicalAnd(){
        Expr expr = parseEquality();
        while(match(TokenType.AND_AND)){
            Token op = previous();
            Expr right = parseEquality();
            expr = new Expr.Binary(expr, op, right);
        }
        return expr;
    }

    private Expr parseEquality(){
        Expr expr = parseComparison();
        while (match(TokenType.EQUAL_EQUAL, TokenType.BANG_EQUAL)){
            Token op = previous();
            Expr right = parseComparison();
            expr = new Expr.Binary(expr, op, right);
        }
        return expr;
    }

    private Expr parseComparison(){
        Expr expr = parseTerm();
        while(match(TokenType.GREATER, TokenType.GREATER_EQUAL, TokenType.LESS, TokenType.LESS_EQUAL)){
            Token op = previous();
            Expr right = parseTerm();
            expr = new Expr.Binary(expr, op, right);
        }
        return expr;
    }

    private Expr parseTerm(){
        Expr expr = parseFactor();
        while(match(TokenType.PLUS, TokenType.MINUS)){
            Token op = previous();
            Expr right = parseFactor();
            expr = new Expr.Binary(expr, op, right);
        }
        return expr;
    }

    private Expr parseFactor(){
        Expr expr = parseUnary();
        while(match(TokenType.SLASH, TokenType.PERCENT, TokenType.STAR)){
            Token op = previous();
            Expr right = parseUnary();
            expr = new Expr.Binary(expr, op, right);
        }
        return expr;
    }

    private Expr parseUnary(){
        if (match(TokenType.BANG, TokenType.MINUS)){
            Token op = previous();
            Expr operand = parseUnary();
            return new Expr.Unary(op, operand);
        }
        return parsePrimary();
    }

    private Expr parsePrimary(){
        if (match(TokenType.TRUE)) return new Expr.BoolLiteral(previous(), true);
        if (match(TokenType.FALSE)) return new Expr.BoolLiteral(previous(), false);
        if (match(TokenType.INT_LITERAL)) return parseIntLiteral(previous());
        if (match(TokenType.CHAR_LITERAL)) return new Expr.CharLiteral(previous(), decodeChar(previous()));
        if (match(TokenType.STRING_LITERAL)) return new Expr.StringLiteral(previous(), decodeString(previous()));

        if (match(TokenType.IDENT)){
            Token name = previous();
            if (match(TokenType.LPAREN)){
                return finishCall(name);
            }
            return new Expr.Variable(name);
        }

        if (match(TokenType.LPAREN)){
            Expr expr = parseExpression();
            consume(TokenType.RPAREN, "Expected ')' after expression.");
            return expr;
        }

        throw error(peek(), "Expected expression.");
    }

    private Expr finishCall(Token callee){
        List<Expr> arguments = new ArrayList<>();
        if (!check(TokenType.RPAREN)){
            do{
                arguments.add(parseExpression());
            }while(match(TokenType.COMMA));
        }
        consume(TokenType.RPAREN, "Expected ')' after arguments.");
        return new Expr.Call(callee, arguments);
    }

    private Expr parseIntLiteral(Token token){
        try{
            long value = Long.parseLong(token.lexeme());
            return new Expr.IntLiteral(token, value);
        }catch (NumberFormatException e){
            throw error(token, "Integer literal out of 64-bit signed range.");
        }
    }

    private char decodeChar(Token token){
        String raw = token.lexeme();
        String actual = raw.substring(1, raw.length()-1);
        if (actual.length()==1) return actual.charAt(0);
        if (actual.charAt(0)=='\\' && actual.length()>=2){
            return switch(actual.charAt(1)) {
                case 'n' -> '\n';
                case 't' -> '\t';
                case '\\' -> '\\';
                case '\'' -> '\'';
                default -> actual.charAt(1);
            };
        }
        return '\0';
    }

    private String decodeString(Token token){
        String raw = token.lexeme();
        String actual = raw.substring(1, raw.length()-1);
        StringBuilder sb = new StringBuilder();
        for (int i=0; i<actual.length(); i++){
            char c = actual.charAt(i);
            if (c == '\\' && i + 1 < actual.length()) {
                char next = actual.charAt(++i);
                switch (next) {
                    case 'n' -> sb.append('\n');
                    case 't' -> sb.append('\t');
                    case '\\' -> sb.append('\\');
                    case '"' -> sb.append('"');
                    default -> sb.append(next);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();        
    }

    // ================= Declarations & Statements =================

    private Program.FuncDecl parseFunction(){
        consume(TokenType.PROC, "Expected 'proc' to start a function declaration.");
        Token name = consume(TokenType.IDENT, "Expected function name.");
        consume(TokenType.LPAREN, "Expected '(' after function name.");
        
        List<Program.Param> params = new ArrayList<>();
        if (!check(TokenType.RPAREN)){
            do{
                Token paramType = parseBaseType("Expected parameter type.");
                Token paramName = consume(TokenType.IDENT, "Expected parameter name.");
                params.add(new Program.Param(paramType, paramName));
            }while(match(TokenType.COMMA));
        }

        consume(TokenType.RPAREN, "Expected ')' after parameters.");
        consume(TokenType.ARROW, "Expected '->' before return type.");
        Token returnType = parseType("Expected return type.");
        Stmt.Block body = parseBlock();
        return new Program.FuncDecl(name, params, returnType, body);
    }

    private Token parseBaseType(String message){
        if (match(TokenType.INT, TokenType.STRING, TokenType.CHAR, TokenType.BOOLEAN)){
            return previous();
        }
        throw error(peek(), message);
    }

    private Token parseType(String message){
        if (match(TokenType.INT, TokenType.STRING, TokenType.CHAR, TokenType.BOOLEAN, TokenType.VOID)){
            return previous();
        }
        throw error(peek(), message);
    }

    private Stmt.Block parseBlock(){
        consume(TokenType.LBRACE, "Expected '{' to start block.");
        
        List<Stmt> statements = new ArrayList<>();
        while(!check(TokenType.RBRACE)){
            try{
                statements.add(parseStatement());
            }catch (ParseException e){
                synchronize();
            }
        }

        consume(TokenType.RBRACE, "Expected '}' after block.");
        return new Stmt.Block(statements);
     }

    private Stmt parseStatement(){
        if (check(TokenType.INT) || check(TokenType.STRING) || check(TokenType.CHAR) || check(TokenType.BOOLEAN)){
            return parseVarDecl();
        }
        if (check(TokenType.IF)) return parseIfStatement();
        if (check(TokenType.WHILE)) return parseWhileStatement();
        if (check(TokenType.PRINT)) return parsePrintStatement();
        if (check(TokenType.RETURN)) return parseReturnStatement();
        if (check(TokenType.BREAK)) return parseBreakStatement();
        if (check(TokenType.CONTINUE)) return parseContinueStatement();
        if (check(TokenType.IDENT) && checkNext(TokenType.EQUAL)) return parseAssignStatement();
        return parseExpressionStatement();
    }

    private Stmt parseVarDecl(){
        Token type = parseBaseType("Expected variable type.");
        Token name = consume(TokenType.IDENT, "Expected variable name.");
        Expr initializer = null;

        if (match(TokenType.EQUAL)){
            initializer = parseExpression();
        }
        consumeSemicolon("Expected ';' after variable declaration.");
        return new Stmt.VarDecl(type, name, initializer);
    }

    private Stmt parseAssignStatement(){
        Token name = consume(TokenType.IDENT, "Expected variable name.");
        consume(TokenType.EQUAL, "Expected '=' in assignment.");
        Expr value = parseExpression();
        consumeSemicolon("Expected ';' after assignment.");
        return new Stmt.Assign(name, value);
    }

    private Stmt parseIfStatement(){
        Token keyword = consume(TokenType.IF, "Expected 'if'.");
        consume(TokenType.LPAREN, "Expected '(' after 'if'.");
        Expr condition = parseExpression();
        consume(TokenType.RPAREN, "Expected ')' after condition.");
        Stmt.Block thenBranch = parseBlock();

        Stmt elseBranch = null;
        if (match(TokenType.ELSE)){
            if (check(TokenType.IF)){
                elseBranch = parseIfStatement();
            }else{
                elseBranch = parseBlock();
            }
        }
        return new Stmt.If(keyword, condition, thenBranch, elseBranch);
    }

    private Stmt parseWhileStatement(){
        Token keyword = consume(TokenType.WHILE, "Expected 'while'.");
        consume(TokenType.LPAREN, "Expected '(' after 'while'.");
        Expr condition = parseExpression();
        consume(TokenType.RPAREN, "Expected ')' after while condition.");
        Stmt.Block body = parseBlock();
        return new Stmt.While(keyword, condition, body);
    }

    private Stmt parsePrintStatement(){
        Token keyword = consume(TokenType.PRINT, "Expected 'print'.");
        consume(TokenType.LPAREN, "Expected '(' after 'print'.");
        Expr expression = parseExpression();
        consume(TokenType.RPAREN, "Expected ')' after print expression.");
        consumeSemicolon("Expected ';' after print statement.");
        return new Stmt.Print(keyword, expression);
    }

    private Stmt parseReturnStatement(){
        Token keyword = consume(TokenType.RETURN, "Expected 'return'.");
        Expr value = null;
        if (!check(TokenType.SEMICOLON)){
            value = parseExpression();
        }
        consumeSemicolon("Expected ';' after return statement.");
        return new Stmt.Return(keyword, value);
    }

    private Stmt parseBreakStatement(){
        Token keyword = consume(TokenType.BREAK, "Expected 'break'.");
        consume(TokenType.SEMICOLON, "Expected ';' after 'break'.");
        return new Stmt.Break(keyword);
    }

    private Stmt parseContinueStatement(){
        Token keyword = consume(TokenType.CONTINUE, "Expected 'continue'.");
        consumeSemicolon("Expected ';' after 'continue'.");
        return new Stmt.Continue(keyword);
    }

    private Stmt parseExpressionStatement(){
        Expr expr = parseExpression();
        consumeSemicolon("Expected ';' after expression.");
        return new Stmt.Expression(expr);
    }

}

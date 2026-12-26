package vyomc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Lexer{
//resulting lists declaration that the lexer will return
	private final String source;
	private final List<Token> tokens = new ArrayList<>();
	private final List<LexerError> err = new ArrayList<>();

//variable declaration required for the lexical analysis process
	private int start=0;
	private int current=0;
	private int line=1;
	private int column=1;
	private int tokenLine=1;
	private int tokenColumn=1;

//this is a map of keywords
	private static final Map<String, TokenType> KEYWORDS = Map.ofEntries(
		Map.entry("proc", TokenType.PROC),
		Map.entry("if", TokenType.IF),
		Map.entry("else", TokenType.ELSE),
		Map.entry("while", TokenType.WHILE),
		Map.entry("return", TokenType.RETURN),
		Map.entry("break", TokenType.BREAK),
		Map.entry("continue", TokenType.CONTINUE),
		Map.entry("print", TokenType.PRINT),
		Map.entry("int", TokenType.INT),
		Map.entry("bool", TokenType.BOOLEAN),
		Map.entry("char", TokenType.CHAR),
		Map.entry("string", TokenType.STRING),
		Map.entry("viod", TokenType.VOID),
		Map.entry("true", TokenType.TRUE),
		Map.entry("false", TokenType.FALSE)
	);

//constructor 
	public Lexer(String source){
		this.source = source;
	}
//methods

	//initiates the process of tokenization
	public LexerResult tokenize(){
		while (!isAtEnd()){
			start = current;
			tokenLine = line;
			tokenColumn = column;
			scanToken();
		}
		tokens.add(new Token(TokenType.EOF, "", line, column));
		return new LexerResult(tokens, err);
	}

	//used to scan tokens
	private void scanToken(){
		char c = advance();
		switch(c) {
			//Delimiters(6)
			case '(' -> addToken(TokenType.LPAREN);
			case ')' -> addToken(TokenType.RPAREN);
			case '{' -> addToken(TokenType.LBRACE);
			case '}' -> addToken(TokenType.RBRACE);
			case ',' -> addToken(TokenType.COMMA);
			case ';' -> addToken(TokenType.SEMICOLON);

			//Single character arithmetic (4)
			case '+' -> addToken(TokenType.PLUS);
			case '*' -> addToken(TokenType.STAR);
			case '/' -> addToken(TokenType.SLASH);
			case '%' -> addToken(TokenType.PERCENT);

			//1-char or 2-char operators (10)
			case '-' -> addToken(match('>') ? TokenType.ARROW : TokenType.MINUS);
			case '=' -> addToken(match('=') ? TokenType.EQUAL_EQUAL : TokenType.EQUAL);
			case '!' -> addToken(match('=') ? TokenType.BANG_EQUAL : TokenType.BANG);
			case '<' -> addToken(match('=') ? TokenType.LESS_EQUAL : TokenType.LESS);
			case '>' -> addToken(match('=') ? TokenType.GREATER_EQUAL : TokenType.GREATER);

			//Strictly 2-char logical operator (2)
			case '&' -> {
				if (match('&')){
					addToken(TokenType.AND_AND);
				}else{
					addError("Unexpected Character '&'. Did you mean '&&'?");
				}
			}
			case '|' -> {
				if (match('|')){
					addToken(TokenType.OR_OR);
				}else{
					addError("Unexpected Character '|'. Did you mean '||'?");
				}
			}

			//Comments
			case '~' -> {
				if (match('~')){
					lineComment();
				}else{
					addError("Unexpected character '~'. Did you mean '~~' for a comment?");
				}
			}
			case '$' -> {
				if (match('~')){
					blockComment();
				}else{
					addError("Unexpected character '$'. Did you mean '$~' for a block comment?");
				}
			}

			// Whitespace (ignored; '\n' already bumped line/column in advance())
            case ' ', '\r', '\t', '\n' -> {}

			case '"' -> stringLiteral();
			case '\'' -> charLiteral();

			//Numbers, identifiers, keywords, or illegal characters
            default -> {
				if (isDigit(c)) number();
				else if(isAlpha(c)) identifier();
				else addError("Unexpected character '" + c + "'.");
			}			
		}
	}

	//used the indicate that the cursor has reached the end of the source file
	private boolean isAtEnd(){
		return current >= source.length();
	}

	//used to advance the cursor reading the source file
	private char advance(){
		char c = source.charAt(current++);
		if (c=='\n'){
			line++;
			column=1;
		}else{
			column++;
		}
		return c;
	}

	//used to comment a line
	private void lineComment(){
		while(peek() != '\n' && !isAtEnd()){
			advance();
		}
	}

	//used to comment a block i.e multi line commenting
	private void blockComment(){
		while (!isAtEnd()){
			if (peek()=='~' && peekNext()=='$'){
				advance();
				advance();
				return;
			}
			advance();
		}
		addError("Unterminated multi-line comment.");
	}

	//used to peek the value of currect word or token
	private char peek(){
		if (isAtEnd()){
			return '\0';
		}
		return source.charAt(current);
	}

	//used to peek the next word or token
	private char peekNext(){
		if (current+1 >= source.length()){
			return '\0';
		}
		return source.charAt(current+1);
	}

	//used the match the expected character or word with the current character of word
	private boolean match(char expected){
		if (isAtEnd() || source.charAt(current) != expected){
			return false;
		}
		advance();
		return true;
	}

	//creates a Token type object
	private void addToken(TokenType type){
		String text = source.substring(start, current);
		tokens.add(new Token(type, text, tokenLine, tokenColumn));
	}

	//creates a LexerError type object
	private void addError(String message){
		err.add(new LexerError(message, tokenLine, tokenColumn));
	}

	private void stringLiteral(){
		while(peek() != '"' && peek() != '\n' && !isAtEnd()){
			if (peek() == '\\'){
				advance();
				if (isAtEnd() || peek() == '\n'){
					addError("Unterminated String Literal.");
					return;
				}
				char esc = advance();
				if (esc!='n' && esc!='t' && esc!='\\' && esc!='"'){
					addError("Invalid escape sequence '\\"+esc+"' in string literal.");
				}
			}else{
				advance();
			}
		}

		if (isAtEnd() || peek()=='\n'){
			addError("Unterminated string literal.");
			return;
		}
		advance();
		addToken(TokenType.STRING_LITERAL);
	}


	public void charLiteral(){
		if (peek()=='\''){
			advance();
			addError("Empty character literal.");
			return;
		}

		if (isAtEnd() || peek()=='\n'){
			addError("Unterminated char literal.");
			return;
		}

		if (peek()=='\\'){
			advance();
			if (isAtEnd() || peek()=='\n'){
				addError("unterminated char literal.");
				return;
			}
			char esc = advance();
			if (esc!='n' && esc!='t' && esc!='\\' && esc!='\''){
				addError("Invalid escape sequence '\\"+esc+"' in Character literal.");
			}
		}else{
			advance();
		}

		if (peek()=='\''){
			advance();
			addToken(TokenType.CHAR_LITERAL);
			return;
		}

		while (peek() != '\'' && peek() != '\n' && !isAtEnd()) {
            advance();
        }
        if (peek() == '\'') {
            advance(); // consume closing '\''
            addError("Character literal must contain a single character.");
        } else {
            addError("Unterminated character literal.");
        }
	}

	
	private void number() {
        while (isDigit(peek())) {
            advance();
        }
        addToken(TokenType.INT_LITERAL);
    }

	private void identifier() {
        while (isAlphaNumeric(peek())) {
            advance();
        }
        String text = source.substring(start, current);
        TokenType type = KEYWORDS.getOrDefault(text, TokenType.IDENT);
        addToken(type);
    }

	
	private boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

	private boolean isAlpha(char c) {
        return (c >= 'a' && c <= 'z')
            || (c >= 'A' && c <= 'Z')
            || c == '_';
    }

	private boolean isAlphaNumeric(char c) {
        return isAlpha(c) || isDigit(c);
    }
}

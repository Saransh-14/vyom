package vyomc;

public record LexerError(
String message,
int line,
int column){
	@Override
		public String toString(){
		return "line:"+line+"|column:"+column+"|message: "+message;
	}
}

package vyomc;

public enum VyomType{
    INT,
    CHAR,
    BOOL,
    STRING,
    ERROR,
    VOID;

    public static VyomType fromToken(TokenType type){
        return switch (type){
            case INT -> INT;
            case CHAR -> CHAR;
            case BOOLEAN -> BOOL;
            case STRING -> STRING;
            case VOID -> VOID;
            default -> ERROR;
        };
    }

    public String displayName(){
        return switch(this){
        case INT -> "int";
        case CHAR -> "char";
        case STRING -> "string";
        case BOOL -> "bool";
        case VOID -> "void";
        case ERROR -> "<error>>";
        };
    }
}

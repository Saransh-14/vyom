package vyomc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

public class SemanticAnalyzer {

    // Function signature ka compact blueprint (sirf header info, body nahi)
    private record FuncSig(
        Token name,
        List<VyomType> paramTypes,
        Token returnTypeToken,
        VyomType returnType
    ){}

    private final Program program;
    private final List<SemanticError> err = new ArrayList<>();
    private final Map<String, FuncSig> functions = new HashMap<>();
    private Scope scope;
    private Set<Symbol> initialized = new HashSet<>();
    private VyomType currentReturnType = VyomType.VOID;
    private int loopDepth = 0;

    public SemanticAnalyzer(Program program){
        this.program = program;
    }

    public SemanticResult analyze(){
        // Pass 1: saare function headers collect karo + root() verify karo
        for (Program.FuncDecl fn: program.functions()){
            registerFunction(fn);
        }
        checkEntryPoint();

        // Pass 2: har function ki body check karenge (Step 4 mein bharenge)
        for (Program.FuncDecl fn: program.functions()){
            checkFunction(fn);
        }

        return new SemanticResult(program, err);
    }

    private void registerFunction(Program.FuncDecl fn){
        String name = fn.name().lexeme();
        if (functions.containsKey(name)){
            error(fn.name(), "Duplicate function declaration '" + name + "'.");
            return;
        }

        List<VyomType> paramTypes = new ArrayList<>();
        for(Program.Param param: fn.params()){
            paramTypes.add(VyomType.fromToken(param.type().type()));
        }

        VyomType returnType = VyomType.fromToken(fn.returnType().type());
        functions.put(name, new FuncSig(fn.name(), paramTypes, fn.returnType(), returnType));
    }

    private void checkEntryPoint(){
        FuncSig root = functions.get("root");
        if (root==null){
            error(1, 1, "Missing entry point function 'proc root() -> int'.");
            return;
        }
        if (!root.paramTypes().isEmpty()){
            error(root.name(), "Function 'root' must take 0 parameters, got " + root.paramTypes().size() + ".");
            return;
        }
        if (root.returnType != VyomType.INT){
            error(root.returnTypeToken(),
                "Function 'root' must return 'int', got '" + root.returnType().displayName() + "'.");
        }
    }

    private void checkFunction(Program.FuncDecl fn) {
        // Step 4 mein yahan scope, initialization, statements aur return-path check aayega
    }

    private void error(Token token, String message){
        error(token.line(), token.column(), message);
    }

    private void error(int line, int column, String message){
        err.add(new SemanticError(message, line, column));
    }
}

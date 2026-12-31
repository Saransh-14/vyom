package vyomc;
import java.util.HashMap;
import java.util.Map;

public class Scope {    
    private final Scope parent;
    private final Map<String, Symbol> symbols = new HashMap<>();

    public Scope(Scope parent){
        this.parent = parent;
    }

    //this function checks if the variable to be declared already exists in the currnet block or not
    public boolean declare(Symbol symbol){
        String key = symbol.name().lexeme();
        if (symbols.containsKey(key)) return false;
        symbols.put(key, symbol);
        return true;
    }

    //Andar se bahar (current -> parent -> ...) variable dhoondhta hai
    public Symbol resolve(String name){
        Symbol local = symbols.get(name);
        if (local != null) return local;
        if (parent != null) return parent.resolve(name);
        return null;
    }

    public Scope parent(){
        return parent;
    }


}

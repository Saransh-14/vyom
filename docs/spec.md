# vyom v0.1 Language Specification

- **Language:** `vyom`
- **File extension:** `.vym`
- **Compiler command:** `vyomc`
- **Target (initial):** Linux x86-64 (via `.s` assembly, `as`, `ld`)

## 1. Lexical Rules

### Comments & Whitespace
- Whitespace (` `, `\t`, `\r`, `\n`) separates tokens and is otherwise ignored.
- Single-line comment: `~~` through the end of the line.
- Multi-line comment: `$~ ... ~$` (flat, non-nesting; the first `~$` closes it).
- Comment markers inside string (`"..."`) or char (`'...'`) literals are plain text.

### Identifiers & Case Sensitivity
- All keywords and identifiers are **case-sensitive**; keywords are lowercase.
- Identifier pattern: starts with `a-z`, `A-Z`, or `_`, followed by letters, digits, or `_`.

### Keywords
`proc`, `if`, `else`, `while`, `return`, `break`, `continue`, `print`,
`int`, `boolean`, `char`, `string`, `void`, `true`, `false`

### Literals
- **Integer:** one or more ASCII digits (e.g., `0`, `42`). Represents a 64-bit signed value.
- **Boolean:** `true`, `false`.
- **Char:** single-quoted character (e.g., `'a'`), supporting escapes `\n`, `\t`, `\\`, `\'`.
- **String:** double-quoted text (e.g., `"hello\n"`), supporting escapes `\n`, `\t`, `\\`, `\"`.

### Symbols & Operators
- **Delimiters:** `(`, `)`, `{`, `}`, `,`, `;`
- **Function return arrow:** `->`
- **Assignment:** `=`
- **Arithmetic:** `+`, `-`, `*`, `/`, `%`
- **Comparison:** `==`, `!=`, `<`, `<=`, `>`, `>=`
- **Logical:** `&&`, `||`, `!`

## 2. Types (v0.1)
- `int` — 64-bit signed integer
- `boolean` — logical `true` or `false`
- `char` — single character
- `string` — text sequence
- `void` — allowed only as a function return type (procedure returns no value)

*(Excluded from v0.1: `float`, `double`.)*

## 3. Operator Precedence (Highest to Lowest)
1. Grouping `(expr)`, function calls `name(args...)`, literals, identifiers
2. Unary `-`, `!` (right-associative)
3. Multiplicative `*`, `/`, `%` (left-associative)
4. Additive `+`, `-` (left-associative)
5. Relational `<`, `<=`, `>`, `>=` (left-associative)
6. Equality `==`, `!=` (left-associative)
7. Logical AND `&&` (left-associative)
8. Logical OR `||` (left-associative)

Assignment (`name = expr;`) is a statement in v0.1, not an expression (no `a = b = 1;`).

## 4. Program Structure & Grammar

```ebnf
program     = { func_decl } ;
func_decl   = "proc" IDENT "(" [ param_list ] ")" "->" type block ;
param_list  = type IDENT { "," type IDENT } ;
type        = "int" | "boolean" | "char" | "string" | "void" ;
block       = "{" { stmt } "}" ;

stmt        = var_decl
            | assign_stmt
            | if_stmt
            | while_stmt
            | print_stmt
            | return_stmt
            | break_stmt
            | continue_stmt
            | expr_stmt ;

var_decl    = base_type IDENT [ "=" expr ] ";" ;
base_type   = "int" | "boolean" | "char" | "string" ;
assign_stmt = IDENT "=" expr ";" ;
if_stmt     = "if" "(" expr ")" block { "else" "if" "(" expr ")" block } [ "else" block ] ;
while_stmt  = "while" "(" expr ")" block ;
print_stmt  = "print" "(" expr ")" ";" ;
return_stmt = "return" [ expr ] ";" ;
break_stmt  = "break" ";" ;
continue_stmt = "continue" ";" ;
expr_stmt   = expr ";" ;

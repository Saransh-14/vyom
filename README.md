# vyom

A statically typed compiled programming language (`vyomc`, `.vym` source files) implemented in Java and targeting native Linux x86-64 binaries via assembly generation (`as` and `ld`).

## Status
- **Part 1 (Setup & v0.1 Spec):** Complete
- **Next:** Part 2 — Lexer (`src/vyomc/`)

## Project Layout
- `docs/spec.md` — Formal v0.1 language specification and grammar
- `src/vyomc/` — Java compiler source code (`package vyomc;`, built with plain `javac`)
- `tests/` — Automated tests for each compiler stage
- `examples/valid/` — Valid `.vym` programs
- `examples/invalid/` — Intentionally invalid `.vym` programs for error-handling tests
- `out/` — Compiled `.class` output (ignored by Git)

## Requirements
- OpenJDK / `javac` (developed on JDK 25)
- GNU Binutils (`as`, `ld`)
- Git

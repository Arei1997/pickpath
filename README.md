# Pickpath

A programming game in which you run a robotic warehouse by writing real **Java**. The robot picks items, fills orders and recharges, doing exactly what your code tells it. Grow from a garage to a mega-depot, or take on challenge levels scored on speed and code size.

> **Status:** early development. The current code is a working prototype of the engine: it compiles Java in memory, runs it on a bot thread, and includes an in-game editor and console. The warehouse game is being built on top of it. See the [design doc](docs/DESIGN.md) for the plan.

## Running the prototype

You need JDK 21 or newer (a JRE alone won't work, because the game compiles your code with `javac`).

```
run.bat          # builds the jar and starts the game
build.bat        # build only
```

## How it works

The editor holds the body of a Java class. Press **Run** (Ctrl+Enter) to compile it in memory and call `run()`. You can add fields, helper methods, records and enums, and `java.util.*` is already imported. Compile errors and runtime exceptions point to the line in your code.

# Pickpath

[![CI](https://github.com/Arei1997/pickpath/actions/workflows/ci.yml/badge.svg)](https://github.com/Arei1997/pickpath/actions/workflows/ci.yml)

A programming game in which you run a robotic warehouse by writing real **Java**. The robot picks items, fills orders and recharges, doing exactly what your code tells it. Play the open sandbox for coins, or take on challenge levels scored on speed (ticks) and code size (tokens).

![The Garage sandbox: an isometric warehouse with the robot charging, and the player's Java code beside it](docs/images/garage.png)

## Playing

You need JDK 21 or newer. A JRE alone won't work, because the game compiles your code with `javac`.

```
./gradlew run          # macOS / Linux
gradlew.bat run        # Windows
```

Your program is the body of a Java class. Press **Run** (Ctrl+Enter) and the robot calls `run()`:

```java
void goTo(Position p) {
    while (getX() < p.x()) move(EAST);
    while (getX() > p.x()) move(WEST);
    while (getY() < p.y()) move(NORTH);
    while (getY() > p.y()) move(SOUTH);
}

public void run() {
    while (true) {
        for (Item item : orders().get(0).items()) {
            goTo(shelfFor(item));
            pick(item);
        }
        goTo(packingStation());
        pack();
    }
}
```

- **Levels tab**: the Garage sandbox plus five tutorial challenges (sequencing, loops, picking, `if` and battery, writing methods).
- **Reference tab**: the full robot API.
- Every action costs one tick, so the same code always produces the same result and the same score.

Progress and code are saved in `~/.pickpath/`.

## Development

```
./gradlew build        # compile (warnings are errors) and run the tests
./gradlew test
```

| Package | Purpose |
| --- | --- |
| `pickpath.api` | What player code sees: `Robot`, `Direction`, `Item`, `Order`, `Position` |
| `pickpath.sim` | Deterministic, headless warehouse simulation |
| `pickpath.content` | Levels, challenges and par scores |
| `pickpath.runtime` | In-memory compiler, script runner, token counter |
| `pickpath.render` | Isometric renderer, drawn entirely from shapes |
| `pickpath.ui` | Swing window, editor, console, level picker |

The core layers (`api`, `sim`, `content`, `runtime`) never import Swing or AWT; a test enforces this. Each challenge has a reference solution in the tests, which must earn gold on both scores, so the pars are always achievable.

See [docs/DESIGN.md](docs/DESIGN.md) for the full design and roadmap.

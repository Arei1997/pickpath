# Pickpath: Design

A programming game in which you run a robotic warehouse by writing real **Java**. The robot does exactly what your code says: it picks items, fills orders, sorts parcels and recharges. Your code decides how well the warehouse runs.

## Decisions

| Area | Decision |
| --- | --- |
| Theme | Robotic warehouse: order picking first, parcel sorting later |
| Structure | Hybrid: an open sandbox economy plus optional challenge levels |
| Audience | Beginners learning Java, through to experienced coders looking for optimisation challenges |
| Time | Simulated ticks: every action costs ticks, and the same code always gives the same result |
| Pressure | Battery: actions drain charge and the robot must return to a charger |
| Robots | One at first; more unlock late; every robot runs the same program and branches on `getId()` |
| Art | Isometric, drawn entirely in code (no image assets) |
| Teaching | All of Java works from the start; tutorial challenges each teach one concept |
| Scoring | Challenges score ticks (speed) and code size (tokens), with bronze/silver/gold pars |
| Editor | In-game editor, plus a watched `.java` file so players can use their own IDE |
| Endgame | Warehouse tiers, from Garage to Mega-depot; the final tier counts as the win |
| Sound | Simple effects generated in code, with a mute toggle |
| Build | Gradle, JUnit 5, GitHub Actions CI |

## Core loop

1. **Orders** arrive on a board, for example `#12: 2× GEAR, 1× BOLT`.
2. The robot moves to the **shelves**, picks the items it needs (carry capacity is limited) and brings them to a **packing station**.
3. A completed order pays coins. Each action uses **battery**, and a robot at 0% stops until it is pushed to a charger, which costs time.
4. Coins buy **upgrades** (battery, capacity, motor speed, more robots) and, eventually, the next **warehouse tier**.

Parcel sorting unlocks in a later tier. Parcels arrive on a conveyor with labels, and the robot routes them into destination bins. This tier is for sorting and routing algorithms.

## Robot API (draft)

Player code is the body of a class that extends `Robot`. It is compiled in memory, and `run()` is called.

```java
public void run() {
    while (true) {
        Order order = nextOrder();
        for (Item item : order.items()) {
            goTo(shelfFor(item));
            pick(item);
        }
        goTo(packingStation());
        pack();
        if (battery() < 30) goTo(charger());
    }
}
```

| Kind | Calls |
| --- | --- |
| Actions (cost ticks; move, pick and pack also cost battery) | `move(Direction)`, `pick(Item)`, `drop()`, `pack()`, `charge()`, `waitTicks(n)` |
| Queries (free) | `getX()`, `getY()`, `battery()`, `carrying()`, `orders()`, `shelfAt(x, y)`, `tileAt(x, y)`, `ticks()`, `getId()` |
| Helpers | `shelfFor(item)`, `packingStation()`, `charger()`, `position()`, `capacity()`, `maxBattery()` |

Rules: every action costs one tick, even when it fails. Queries are free. Robots can drive under shelves and pick from the shelf they are standing on. A robot whose battery is empty is towed to the nearest charger, which costs 50 ticks.

## Simulation

- **Deterministic and headless.** The `sim` package has no Swing dependency. Given the same layout, seed and program, it produces the same ticks. Unit tests and challenge scoring use it directly.
- **Pacing.** In the sandbox, the simulation advances at the speed the viewer chooses. Challenges run headless up to a tick cap, then the recorded run is replayed with animation.
- **Multiple robots.** Each robot's program runs on its own thread. An action blocks until every active robot has submitted its action for the tick, and then the scheduler resolves the tick in robot-id order. That keeps multi-robot runs deterministic. Collisions are resolved by a fixed rule: the lower id moves first, and a blocked robot waits.

## Progression

| Tier | Size | New mechanics |
| --- | --- | --- |
| 1. Garage | 6×6 | Order picking, 1 packing station, 1 charger |
| 2. Depot | 10×10 | Order deadlines and bonuses, carry-capacity upgrades |
| 3. Hub | 14×14 | Second robot, inbound conveyor, parcel sorting |
| 4. Distribution centre | 20×20 | Up to 4 robots, one-way lanes |
| 5. Mega-depot | 28×28 | Up to 8 robots, the final goal |

## Challenges

Hand-made levels, each with a goal, a starting layout and a hint. The early ones double as the tutorial:

1. **First steps**: `move` and sequencing
2. **The long aisle**: `for` loops
3. **Low battery**: `if` and `battery()`
4. **Helper method**: write `goTo(x, y)`
5. **Order list**: collections and iterating over `orders()`
6. Later: pathfinding around obstacles, batching for capacity, sorting parcels, coordinating robots

A challenge is scored on **ticks** (how fast) and **tokens** (how short the code is). Each score is compared with bronze, silver and gold pars, and the best results are saved locally.

## Architecture

```
pickpath/
  api/        what player code sees: Robot, Direction, Item, Order (stable, documented)
  sim/        deterministic world, rules, economy, scheduler (pure Java, heavily tested)
  runtime/    in-memory compiler, script runner, watched-file loader
  content/    tiers, challenges, upgrade catalogue (data)
  render/     isometric renderer with depth sorting, animation, effects
  audio/      generated sound effects
  ui/         Swing window, editor, console, shop, challenge browser
```

Dependency rule: `sim` depends only on `api`, and `ui` and `render` depend on `sim`, never the reverse. The in-memory compiler, script runner, editor and console from the prototype are reused. The world, rules and renderer are new.

## Milestones

- **v0.1, vertical slice** *(done)*: Garage tier, order picking, battery and charger, isometric renderer, in-game editor, 5 tutorial challenges, Gradle build, simulation tests, CI.
- **v0.2**: Shop and upgrades, Depot tier, deadlines, watched-file editing in your own IDE, sound.
- **v0.3**: Hub tier, parcel sorting, second robot with the deterministic scheduler.
- **v0.4**: Remaining tiers, more challenges, saved best scores per challenge.
- **v1.0**: Balance and polish, packaged release.

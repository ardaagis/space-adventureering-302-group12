# Space Adventureering 302

COMP302 Fall 2026 – Group 12 – Design 1 partial demo.

## Run

Java 17 or newer. The game uses standard Java libraries. Compiling all source files
also compiles the JUnit tests currently under `src`, so include the bundled JAR in
`lib/` as shown below. See `requirements.txt` for details.

```
javac -cp "lib/*" -d out $(find src -name "*.java")
java -cp "out:src" sa302.Main
```

On Windows, run with `java -cp "out;src" sa302.Main`.

IntelliJ / Eclipse: open the folder, mark `src` as the source folder, add the JUnit JAR
from `lib` to the build path, and run `sa302.Main`.

## What works
- Main menu: **New Game**, **Build Mode** (placeholder), **Exit**
- New Game (`GameController.selectMapSource(RANDOM)`): arrow keys move the hero
  (walls and enemies block it, Energy decreases); `1` equips the weapon, `2` the armor (SHIELD increases).
- TAKE (`performAction(objectID, TAKE)`, CO5): move next to the Pulse Rifle near the top of
  the map or the Charge Cell on the left and click the item. A pickup uses one inventory
  slot per ground tile the item occupies. The Take command is disabled when there are too few free slots.
- Enemy spawning and Alien state (CO12): every 9 seconds of play time there is one spawn opportunity
  (60% Alien, 30% Android, 10% none, at most 6 enemies, on an empty edge tile). Each Alien shows
  "Chasing" when the hero is within 5 tiles and "Roaming" otherwise, on the map and in the console.
  Aliens take one legal step per 500 active milliseconds, following a shortest path when chasing
  and choosing a random legal neighbor when roaming.
  Nothing spawns while the game is paused.

## Run the Alien AI checks (CO12 / Issue #4)

Use JDK 17 or newer. For a fresh checkout of `main`:

```sh
git clone -b main https://github.com/ardaagis/space-adventureering-302-group12.git
cd space-adventureering-302-group12
```

From the repository root, compile the test and its dependencies, then run it.
These commands work on Windows, macOS and Linux.

```sh
javac --release 17 -encoding UTF-8 -d out -sourcepath src test/sa302/domain/model/AlienAiCheck.java
java -cp out sa302.domain.model.AlienAiCheck
```

The check supplies active game timestamps directly. It tests Chasing and Roaming
transitions at the five-cell boundary, diagonal distance rounding, movement timing,
walls and occupied tiles. A successful run ends with:

```text
ALL ALIEN AI CHECKS PASSED
```

## Run the game clock check (Issue #2)

```sh
javac -d out -sourcepath src test/sa302/foundation/timing/ClockCheck.java
java -cp out sa302.foundation.timing.ClockCheck
```

It runs in real time for about 40 seconds and checks the ticks at 9 and 18 seconds, that
restarting or pausing never creates a second timer, and that paused time is not counted.
A successful run ends with `ALL CHECKS PASSED`.

## Packages (logical architecture, Design 1 Section 1)
| Layer | Package | Classes in this demo |
|---|---|---|
| UI | `sa302.ui.screens` | MainMenuScreen, PlayScreen (implements GameListener) |
| Application | `sa302.application.controllers` | GameController, GameListener, MapSource |
| Domain | `sa302.domain.model` | PlaySession, Level, Tile, Character, Hero, Enemy, EnemyFactory, AlienBehavior, Inventory, InventorySlot, Item, Container, Action, TakeAction, Effect, ActionName, Direction, ItemKind, Result |
| Domain | `sa302.domain.generation` | LevelGenerator |
| Foundation | `sa302.foundation.timing` | GameClock, TickListener |

## Design alternatives in the code (Design 1, Section 5)
- 5.1 Actions: `Action` and `Effect` interfaces in `sa302.domain.model`. The TAKE interaction uses `TakeAction`.
- 5.2 `Character` is the abstract superclass of `Hero` and `Enemy`; a `Tile` holds one `Character` occupant.
- 5.3 `Item` has a `kind` attribute (`ItemKind`) instead of one subclass per kind.
- 5.4 Observer: `GameClock` notifies `TickListener`, implemented by `GameController`.
  On every tick `GameController` also notifies `GameListener`, implemented by `PlayScreen`,
  which redraws the map, time and enemy count. Remaining UI Observer work is tracked in #5.

The UI only calls GameController; the game rules are in the domain classes (Model-View separation).
Sprites in `src/sa302/ui/assets` are cut from the course tilesets.

## CO5: key TAKE demo and regression checks

The floor key at **row 5, column 3** (zero based) offers `TakeAction`, just like
other ground items. It occupies one tile and therefore consumes one inventory slot.
The hero can stand beside it or walk over it, then click it and choose **Take Key**.

Compile the game and the standalone test/demo helpers (Java 17+; use the bundled JUnit JAR):

```sh
javac -cp "lib/*" -d out $(find src test -name '*.java')
java -Djava.awt.headless=true -cp out:src sa302.TakeCheck
```

On Windows use `out;src` as the classpath; the `find` command above is for macOS/Linux.
In an IDE, mark `test` as an additional source folder and run `sa302.TakeCheck`.

Repeatable presentation (helpers are under `test`, not in the production game):

```sh
java -cp out:src sa302.TakeDemo normal
java -cp out:src sa302.TakeDemo last-slot
java -cp out:src sa302.TakeDemo full
```

Run one mode at a time and close its window before starting the next.

1. **normal:** the hero starts immediately left of the key. Point out **Inventory 2/16**
   and its 4x4 grid. Click the **K** on the adjacent tile, choose **Take Key**.
   Show **Inventory 3/16**, the K in the next slot, and the now-empty ground tile.
   Say: "CO5 transfers the same key from the level to exactly one inventory slot."
2. **last-slot:** start at **15/16**. Take the key; show **16/16** and the empty ground tile.
3. **full:** start at **16/16**. Click the key. **Take Key** is disabled, with
   "Not enough free inventory slots". Dismiss the menu; the key remains on the map.
4. Run `TakeCheck` to show repeated TAKE requests are rejected even when sent directly
   to the controller: after success they return `ACTION_UNAVAILABLE`; while full they
   return `INVENTORY_FULL`. Neither duplicates the key nor changes existing slots.

The helpers use the generated level, real `GameController`, `TakeAction` and `PlayScreen`.
They stop the game clock for the fixture, position the hero beside the key, and
optionally add filler cells for the capacity cases. Normal New Game behavior is
unchanged apart from enabling TAKE on the key. Keep `src` on the classpath as shown
above so the original sprite assets load.

Optional screenshots of the real Swing panel, rendered without opening a window:

```sh
java -Djava.awt.headless=true -cp out:src sa302.TakeDemo screenshots screenshots
```

## OPEN and SEARCH diagrams

[View the two-page interaction diagrams](docs/diagrams/OPEN-SEARCH-interactions.pdf).
These are proposed interactions; OPEN and SEARCH execution is not implemented yet.

## AI usage

[Brief AI usage declaration](docs/ai-usage/Arda_AI_Usage_Declaration.pdf).


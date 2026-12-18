# Space Adventureering 302

COMP302 Fall 2026 – Group 12 – Design 1 partial demo.

## Run
Java 17 or newer.

```
javac -d out $(find src -name "*.java")
java -cp out:src sa302.Main          (Windows: java -cp "out;src" sa302.Main)
```

IntelliJ / Eclipse: open the folder, mark `src` as the source folder, run `sa302.Main`.

## What works
- Main menu: **New Game**, **Build Mode** (placeholder), **Exit**
- New Game (`GameController.selectMapSource(RANDOM)`): arrow keys move the hero
  (walls and enemies block it, Energy decreases); `1` equips the weapon, `2` the armor (SHIELD increases).
- TAKE (`performAction(objectID, TAKE)`, CO5): move next to the Pulse Rifle near the top of
  the map or the Charge Cell on the left and click the item. A pickup uses one inventory
  slot per ground tile the item occupies. The Take command is disabled when there are too few free slots.

## Run the Alien AI checks (CO12 / Issue #4)

Use JDK 17 or newer and the `evrim/alien-ai` branch. For a fresh checkout:

```sh
git clone -b evrim/alien-ai https://github.com/ardaagis/space-adventureering-302-group12.git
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

## Packages (logical architecture, Design 1 Section 1)
| Layer | Package | Classes in this demo |
|---|---|---|
| UI | `sa302.ui.screens` | MainMenuScreen, PlayScreen (implements GameListener) |
| Application | `sa302.application.controllers` | GameController, GameListener, MapSource |
| Domain | `sa302.domain.model` | PlaySession, Level, Tile, Character, Hero, Enemy, Inventory, InventorySlot, Item, Container, Action, Effect, ActionName, Direction, ItemKind, Result |
| Domain | `sa302.domain.generation` | LevelGenerator |

## Design alternatives in the code (Design 1, Section 5)
- 5.1 Actions: `Action` and `Effect` interfaces in `sa302.domain.model`. The TAKE interaction uses `TakeAction`.
- 5.2 `Character` is the abstract superclass of `Hero` and `Enemy`; a `Tile` holds one `Character` occupant.
- 5.3 `Item` has a `kind` attribute (`ItemKind`) instead of one subclass per kind.
- 5.4 Observer: `PlayScreen` implements `GameListener`, so the controller never depends on a screen class.

The UI only calls GameController; the game rules are in the domain classes (Model-View separation).
Sprites in `src/sa302/ui/assets` are cut from the course tilesets.

# Space Adventureering 302

COMP302 Fall 2026 – Group 12 – Demo 1.

## Run
Java 17 or newer.

```
javac -d out $(find src -name "*.java")
java -cp out:src sa302.Main
```

On Windows, launch with `java -cp "out;src" sa302.Main`.

IntelliJ / Eclipse: open the folder, mark `src` as the source folder, run `sa302.Main`.

## What works
- Main menu: **New Game**, **Build Mode** (placeholder), **Exit**
- New Game (`GameController.selectMapSource(RANDOM)`): arrow keys move the hero
  (walls and enemies block it, Energy decreases); `1` equips the weapon, `2` the armor (SHIELD increases).
- TAKE (`performAction(objectID, TAKE)`, CO5): move next to the Pulse Rifle near the top of
  the map or the Charge Cell on the left and click the item. A pickup uses one inventory
  slot per ground tile the item occupies. The Take command is disabled when there are too few free slots.

- The top bar shows current hero stats and elapsed play time. **Pause** freezes the clock,
  movement, equipment and TAKE. **Resume** continues the same session.
- The starting Alien checks its distance to the hero every 500 ms of active play.
  Within five cells it chases the hero (**red !**) and stops on an adjacent tile.
  Farther away it roams (**yellow ?**). Pause freezes the Alien and its decision timer.
  Additional timed spawns are tracked in #3.

## Check the Observer
With a JDK 17+ on macOS or Linux, run:

```
javac --release 17 -d out $(find src test -name "*.java")
java -cp out:src sa302.application.controllers.ObserverCheck
java -cp out:src sa302.domain.model.AlienAiCheck
java -cp out:src sa302.ui.screens.AlienIndicatorCheck
java -cp out:src sa302.foundation.timing.ClockCheck
```

The observer check adds an enemy between two ticks to test an automatic redraw independently
of the spawn algorithm. `AlienAiCheck` checks detection, movement and obstacles.
`AlienIndicatorCheck` tests isolated state changes, then drives the starting Alien
through a chase, pause and return to roaming. A separate test places a key and five extra enemies
on the board. It checks both sprites and follows the key into inventory after TAKE.
These test placements do not change the starting map or implement spawning.
The clock check takes about 40 seconds.

### Alien state integration (issues #4, #5 and #7)

`PlaySession` passes active milliseconds to `Level.actEnemies`. Each enemy checks
whether it is due to act. `GameViewState` reads the resulting position and
`getAlienState()` together so the marker follows the Alien on the same tick.

The Observer flow extends Design 1 Figure A and section 5.4.

```mermaid
sequenceDiagram
    participant Clock as GameClock
    participant Controller as GameController
    participant Session as PlaySession
    participant Level
    participant View as PlayScreen
    Clock->>Controller: onTick(playTime)
    Controller->>Session: manageEnemies(playTime)
    opt Session running
        Session->>Level: actEnemies(hero, elapsedTime)
    end
    Controller->>Controller: Capture GameViewState with Alien states
    opt Visible state changed
        Controller->>View: onGameStateChanged(snapshot)
        View->>View: repaint()
    end
```

### Standalone Alien AI checks (CO12 / Issue #4)

Use JDK 17 or newer. From the repository root, compile the test and its dependencies, then run it.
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
| Application | `sa302.application.controllers` | GameController, GameListener, GameViewState, MapSource |
| Foundation | `sa302.foundation.timing` | GameClock, TickListener |
| Domain | `sa302.domain.model` | PlaySession, Level, Tile, Character, Hero, Enemy, AlienBehavior, Inventory, InventorySlot, Item, Container, Action, TakeAction, Effect, ActionName, Direction, ItemKind, Result |
| Domain | `sa302.domain.generation` | LevelGenerator |

## Design alternatives in the code (Design 1, Section 5)
- 5.1 Actions: `Action` and `Effect` interfaces in `sa302.domain.model`. The TAKE interaction uses `TakeAction`.
- 5.2 `Character` is the abstract superclass of `Hero` and `Enemy`; a `Tile` holds one `Character` occupant.
- 5.3 `Item` has a `kind` attribute (`ItemKind`) instead of one subclass per kind.
- 5.4 Observer (Figure A): `GameController` implements `TickListener` and advances the session.
  It sends `GameListener.onGameStateChanged(GameViewState)` on registration and whenever
  an action or tick changes visible data. `PlayScreen` paints the immutable snapshot on the
  Swing event thread. The TAKE popup still reads the selected item's name and ID from
  `selectObject` and sends the ID back to the controller for validation.

The UI only calls GameController; the game rules are in the domain classes (Model-View separation).
Sprites in `src/sa302/ui/assets` are cut from the course tilesets.

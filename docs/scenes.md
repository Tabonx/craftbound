# Scenes

A scene plays the real client without a visible window: it enters a fresh flat world, sets it up,
clicks through the book and saves screenshots. Use it to see your own UI changes.

```
scripts/scenes run                    # every scene in scenes/, exits 1 when one fails
scripts/scenes run recipe narrow      # just these
scripts/scenes -v 26.1.2 run          # on another Minecraft version, 1.21.1 by default
```

Screenshots land in `versions/<version>/build/scenes/<scene>/`. A failed step leaves `failed.png` and
`failed.txt`, everything that was on screen. The game's log is
`versions/<version>/build/scene-game/logs/latest.log`.

## Exploring

Starting the game takes most of a run. A live game stays up and plays steps as they come:

```
scripts/scenes start
scripts/scenes do "/give @s minecraft:oak_log 4" "open inventory" "click toggle" dump
scripts/scenes do "click entry:minecraft:oak_planks" "screenshot planks"
scripts/scenes do "restart recipe"    # a fresh world with scenes/recipe.scene played in it
scripts/scenes stop
```

Its screenshots land in `build/scenes/live/`. It runs the code it was started with, so restart it after
a change. Left alone, it ends after 30 minutes. One version runs one game at a time.

## Steps

One per line. `#` starts a comment, quotes hold words together.

| Step | What it does |
| --- | --- |
| `/<command>` | Runs a server command as the player, and fails when the command does. |
| `open inventory` | Opens the inventory. |
| `use <x> <y> <z>` | Right-clicks a block and waits for its screen. `0 -60 2` is free and in reach. |
| `click <element> [right] [shift]` | Clicks an element. `here` clicks where the cursor is, in the world too. |
| `hover <element>` | Moves the cursor there. |
| `scroll <element> up\|down` | Turns the wheel over it. |
| `type "<text>"` | Types into whatever has focus. |
| `press <key> [shift]` | Presses a key by the game's name for it: `e`, `escape`, `left.shift`. |
| `size <width> <height> <scale>` | Resizes the window. Scenes start at 1280 720 3. |
| `wait <ticks>` | Waits. Prefer `expect`. |
| `clear` | Clears toasts and chat. |
| `expect <element> [words...]` | Waits until the element shows, with every word in its label. |
| `expect <state>` | Waits until the state has exactly this line, such as `page 1/2`. |
| `expect-not ...` | Waits until it does not. |
| `screenshot <name>` | Saves the screen. |
| `dump [all]` | Prints the state and every element. `all` includes empty slots. |
| `requires <mod>` | Skips the scene in a game without that mod. |

`dump` is where element names come from: `toggle`, `search`, `entry:minecraft:piston`, `tab:redstone`,
`ingredient:1`, `slot:36`. Read it before writing a click, it is cheaper than a screenshot and exact.

Giving an item unlocks what it unlocks in a real game, so progression is set up with `/give`.

## Extending

The kit lives in `src/scene`, runs as part of the mod in development and is never in the jar. Input goes
through the game's own GLFW callbacks, so mixins and screen events see what a player would cause. New
things in the book become clickable in `BookProbe`.

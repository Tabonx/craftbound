# Scenes

A scene plays the real client without a visible window: it enters a fresh, flat and peaceful world, sets it up,
clicks through the book and saves screenshots. Use it to see your own UI changes.

```
scripts/scenes run                    # everything, exits 1 when a scene fails
scripts/scenes run recipe tour/anvil  # just these
scripts/scenes -v 26.1.2 run          # on another Minecraft version, 1.21.1 by default
scripts/scenes -v all run             # on every version
scripts/scenes -m run                 # with other mods in the game, those in scene_mods
scripts/scenes compare                # and show what looks different from before your changes
```

Screenshots land in `versions/<version>/build/scenes/<scene>/`. A failed step leaves `failed.png` and
`failed.txt`, everything that was on screen. The game's log is
`versions/<version>/build/scene-game/logs/latest.log`.

Where `build-slot` is installed, every game waits for a slot of its own, so agents do not slow each other
down. Two runs on the same version in one checkout wait for each other. Do not put `build-slot` in front of
the script: it would hold the slot while it waits, and the games of `-v all` would take turns in it.

`-r <host>` plays on another Mac that `ssh <host>` reaches, `scripts/scenes -r <host> -v all run`. It takes your
uncommitted changes along, and the pictures and the log end up in the same places here, so it waits for a run
on the same version here too. Only the pictures of a scene that failed on the commit to compare with stay there.
That Mac needs what building the mod needs, Git and Java. `start`, `do` and `stop` work only on your own.

## Comparing

`compare` plays the scenes on the commit your branch left main at and on your working tree, and saves
each picture that differs as a before and after pair in `versions/<version>/build/scene-changes/`. Look
at every pair: one you did not expect is a bug. `-b <commit>` picks another commit to compare with, and
its pictures are kept for the next time. Name scenes to compare just those, or leave one out with
`-x <scene>`. `-n` plays your new scenes with the code from before too, for a picture of what they change.

Pictures of the same code are the same. Animations, icons that take turns and the player's hand are held
still, and the client ticks five times as fast as it should. A new clock in the book needs a mixin beside
the `Still...Mixin` ones.

## What is checked by itself

- Every screenshot first checks the layout: the book is inside the window, no two parts of it overlap
  and none covers a slot, a button or a side tab of the screen. A tooltip is at the cursor.
- A tour fails when a screen looks different the first time it is opened, before the book has learned what
  that screen draws beside itself.
- An error in the log that involves Craftbound fails the step it came from. This catches an integration
  that switched itself off. A mixin into JEI or Create that no longer applies logs nothing.
- A full run fails when some screen takes recipes but has no stage. With `-m` it only names them.

What looks wrong is still yours to see. Look at the pictures.

## Stages and tours

`scenes/stages/<name>.stage` holds the steps that build one screen and open it: a crafting table, or a
stock keeper with its whole network. A scene starts from it with `stage <name>`.

Every stage is also played as the scene `tour/<name>`. It takes the screen through the closed book, the
grid and a recipe in a wide, roomy and narrow window, hovers everything, and places a recipe. All of it
is on one picture, `overview.png`. For another screen, write a stage, and give the player what one of its
recipes needs.

The `gallery` scene shows a recipe of every category in the game on `overview-<n>.png`.

## Servers

A scene that starts with `server craftbound`, `server bare` or `server withoutJei` is played on a dedicated server. The steps
after it work as in singleplayer, except `config`. Joining takes about ten seconds, so use it for what a
server does differently: placing recipes, syncing progression, and the fallback on a server without
Craftbound.

The server listens on localhost only and ends with the game. Its log is `server.log` beside the scene's
screenshots, and an error of Craftbound in it fails the step too. The game greets every server with a
wide toast, so `clear` it before opening a screen.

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
| `/<command>` | Runs a server command as the player, and fails when the command does. The step after the last one waits until the client has seen what they did. |
| `open inventory` | Opens the inventory. |
| `stage <name>` | Plays the steps of that stage. |
| `rejoin` | Leaves the world and enters it again. |
| `server craftbound\|bare\|withoutJei [lan]` | Leaves the world and joins a fresh one on a dedicated server, with Craftbound on it, without it, or without JEI as well. With `lan` it is listed as a world a player opened to LAN, so `rejoin` finds it at another address. |
| `upgrade craftbound\|bare\|withoutJei` | Stops the server and starts this kind on the same world, with the player back in it. |
| `config <key> <value>` | Sets a value of Craftbound's config for this world, such as `enabled false`. |
| `gamerule <name> <value>` | Sets a game rule by its name from 1.21.1, on every version. |
| `use <x> <y> <z>` | Right-clicks a block and waits for its screen. `0 -60 2` is free and in reach. |
| `use <entity type>` | Right-clicks the nearest such entity, `use minecraft:villager`. |
| `click <element> [right] [shift]` | Clicks an element. `here` clicks where the cursor is, in the world too. `button:respawn` waits until the player is back. |
| `hover <element>` | Moves the cursor there. |
| `scroll <element> up\|down [notches]` | Turns the wheel over it. A touchpad turns by parts of a notch, such as `0.4`. |
| `type "<text>"` | Types into whatever has focus. |
| `press <key> [shift]` | Presses a key by the game's name for it: `e`, `escape`, `left.shift`. A letter is typed too, as on a real keyboard. |
| `size <width> <height> <scale>` | Resizes the window. Scenes start at 1280 720 3. |
| `wait <ticks>` | Waits. Prefer `expect`. |
| `clear` | Clears toasts and chat. |
| `expect <element> [words...]` | Waits until the element shows, with every word in its label. |
| `expect tooltip "<text>"` | Waits until a tooltip with this text shows. Its lines are joined with spaces. |
| `expect <state>` | Waits until the state has exactly this line, such as `page 1/2`. How many pages there are depends on the version and the mods, `on page 2` and `on last page` do not. |
| `expect-not ...` | Waits until it does not. A toast must not be there at once. |
| `check` | Checks the layout, as `screenshot` does. |
| `screenshot <name>` | Saves the screen. |
| `tour` | Takes the open screen through every state of the book. It opens the screen again by the last `use` or `open` and the `click button:...` steps after it. |
| `gallery` | Shows a recipe of every category. |
| `dump [all]` | Prints the state and every element. `all` includes empty slots. |
| `requires <mod> [versions]` | Skips the scene in a game without that mod, or without those versions of it, such as `minecraft (,1.21.11)`. |

`dump` is where element names come from: `toggle`, `search`, `entry:minecraft:piston`, `tab:redstone`,
`ingredient:1`, `slot:36`, `reserved` for what a mod draws beside its screen, and on a stock keeper
`stock:`, `order:`, `craft:` and `send`. Read it before writing a click, it is cheaper than a screenshot
and exact. `entry:*` is any entry, and `button:Tab#2` the second element named `button:Tab`. The state
also names a toast on show and the item on the cursor: `toast recipes unlocked`,
`carrying 4 minecraft:stick`. After a click it names what the game played since, `heard ui.button.click`. A
recipe too large for its page is `recipe` with the word `shrunk`.

What the narrator would say is there sentence by sentence, `says Redstone tab`, and a button the Tab key
reached is labelled `focused`.

Giving an item unlocks what it unlocks in a real game, so progression is set up with `/give`.

## Extending

The kit lives in `src/scene`, runs as part of the mod in development and is never in the jar. Input goes
through the game's own GLFW callbacks, so mixins and screen events see what a player would cause. New
things in the book become clickable in `BookProbe`. A mod's screen that paints its contents without slots
or widgets gets a probe of its own, like `StockKeeperProbe`.

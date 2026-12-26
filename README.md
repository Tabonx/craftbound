# Craftbound

Recipe book replacement to keep items hidden until you find the ingredients they need.

Craftbound replaces Minecraft's recipe book with one that adds recipes for all the mods
you have installed, through JEI, and turns them into a way to progressively discover the
game as you play.

- **Minecraft:** 1.21.1, 1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11 and 26.1.2
- **Mod loader:** NeoForge
- **Required:** The matching JEI version. It is what knows every mod's recipes, so the book is
  built on it.
- **Optional on 1.21.1:** Create 6.x. Create has no releases for the other supported Minecraft
  versions, so those downloads omit its recipe categories and Ponder integration.

## Screenshots

Every item you pick up unlocks the recipes it is used in.

![New recipes unlocked](docs/images/1-unlock.png)

Browse them by category, search them, and bookmark the ones you need. With a
Bookbinder's Lens, a gold corner marks what would unlock more.

![Recipe book](docs/images/2-browse.png)

Items that come in many variants, like planks, share one slot. Open it to pick the one you want.

![Item variants](docs/images/3-variants.png)

Show only what you can craft from your inventory right now.

![Craftable filter](docs/images/4-craftable-filter.png)

Open any item to see its recipe and place it straight into the grid.

![Crafting recipe](docs/images/5-crafting-recipe.png)

Create's machine recipes, like mixing, show up next to vanilla ones.

![Create machine recipe](docs/images/6-create-recipe.png)

## Playing with the book

The book starts almost empty. Pick up what a recipe is made of, and the machine it is made in, and
the recipe appears.

| Do this | To |
|:---|:---|
| Click an item | See how it is made |
| Right-click an item | See what it is used for, and what is made in it |
| Shift-click an item | Put its recipe straight into the grid, as many times as possible |
| Click the place button | Put the recipe on show into the grid, with Shift as many times as possible |
| Right-click a recipe's category tab | See every recipe of that category |
| Right-click the search box | Clear it |
| Press the chat key (T) | Type into the search |
| Click the back arrow | Go back to the recipe you came from, then to the items |

The search finds names by their words, in any order, and lists what those items are used to make as
well. It understands JEI's search too: `@create` for one mod's items, `#logs` for a tag, `$armor` for
tooltips, `-oak` to leave matches out, `iron|gold` for either, and quotes for an exact phrase.

Craft a **Bookbinder's Lens** from an amethyst shard, two copper ingots and two glass panes, and
right-click with it in hand to bind it into your book. The book then marks the items that would
unlock more recipes. Shift + right-click the recipe book button to take the lens out again.

## Settings

A world or a server reads `config/craftbound-server.toml`. To change one world only, put a copy into
its `serverconfig` folder. Players on a server use the server's settings.

| Setting | Default | What it does |
|:---|:---|:---|
| `enabled` | `true` | Hides recipes until you have found what they are made of |
| `rule` | `ALL_INPUTS` | `ALL_INPUTS` needs every ingredient, `ANY_INPUT` needs just one |
| `gateCategories` | `true` | Hides a machine's recipes until you have the machine |
| `exemptCategories` | `["minecraft:crafting"]` | Categories shown without their machine |
| `gateHintsBehindLens` | `true` | Marks items that unlock more recipes only with a Bookbinder's Lens |

The mod also works when only the player has it. The server then does not have the lens, the marks
always show, and the place button covers only recipes the vanilla recipe book has unlocked. From
Minecraft 1.21.4 on, put JEI on the server as well. Servers no longer send players their recipes, so
without it the book misses some or all crafting and smelting recipes.

## Development

Prerequisite: IntelliJ IDEA. Gradle provisions Java 21 for Minecraft 1.21.x and Java 25 for 26.x.

1. Open the project folder in IntelliJ (it imports the Gradle build automatically).
   Set the Project SDK to Java 21 if prompted.
2. The active project defaults to Minecraft 1.21.1. Switch it when working on another version:

   ```sh
   ./gradlew "Set active project to 1.21.8"
   ```

   Use `./gradlew "Reset active project"` before committing.
3. Run the **client** run configuration to launch the active version. Minecraft 1.21.1 includes
   Create by default; adding `-PnoCreate` starts it without Create, Ponder, Flywheel and Registrate.
4. Build every supported version with:

   ```sh
   ./gradlew buildAll
   ```

   Each jar is written to `versions/<version>/build/libs/`.

Useful Gradle commands:

- `./gradlew :1.21.1:build` builds one Minecraft version. Without the version it builds all of them.
- `./gradlew :1.21.1:runClient` launches that version's dev client.
- `./gradlew publishAllMods -PpublishDryRun` validates every release without uploading it.
- `./gradlew --refresh-dependencies` refreshes the local dependency cache.
- `./gradlew clean` clears build outputs (does not touch your source).

## License

Craftbound is licensed under the [MIT License](LICENSE).

## Resources

- Create developer docs: https://wiki.createmod.net/developers/
- NeoForge documentation: https://docs.neoforged.net/
- NeoForged Discord: https://discord.neoforged.net/

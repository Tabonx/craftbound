# Changelog

## 0.1.10

### Explanations in the game

- A new player's empty book now says how to fill it: pick up items to discover the recipes they are used in.
- On a server that sends no recipes because it lacks JEI, which happens on Minecraft 1.21.4 to 1.21.10, the empty book now says so.

### Look

- The frame, the back arrow and the buttons of a recipe's page are no longer stretched, they are as sharp as the screen beside them.
- The bookmark button is smaller, which leaves more room for the name above the recipe. Pointing at a name that is still too long shows the whole of it.
- The category tab of something newly unlocked swells for a moment, as in vanilla's book.
- At a furnace, blast furnace and smoker the craftable filter and the place button show a furnace. The search shows its hint and what you type in vanilla's colors.
- The arrows that scroll a long row of tabs look like Minecraft's own, and only show where there are more tabs.
- With a Bookbinder's Lens bound, items that unlock more recipes have a gold corner that is easier to spot, and their tooltip says what it means.

### Recipes and pages

- Right-clicking a machine or another workstation now also shows what is made in it, as JEI does: a furnace shows what it smelts, Create's Mechanical Mixer what it mixes. Before, many of them did nothing.
- Information pages now fill the book's page, with the text as large as everywhere else and the item in the corner.
- Tooltips that a recipe shows between its slots, such as the whole of a shortened text, appear at the cursor again on Minecraft 1.21.8 and newer.
- The page arrows no longer cover a page number of three or more digits, or in a narrow window the recipe book button.

### Placing recipes

- In a storage terminal such as AE2's, the place button now says when items are missing and would be left out, and pointing at it marks them. Shift-clicking an item no longer fills in such a recipe without asking, it opens the recipe instead.
- The place button's tooltip starts with Place Ingredients everywhere, also where items are missing.
- Shift-clicking an item with several recipes now takes the first one that can be placed in the order the book shows them, where those you carry the items for come first. Before, in a mod's screen it could fill in another one.
- The place button now works for tipped arrows, decorated shields, a wet sponge dried over a bucket and, on Minecraft 1.21.1, dyed shulker boxes, dyed toolboxes and suspicious stew. Before, it looked ready but did nothing. On a server without JEI it now says that JEI is missing there.

### Mouse, keyboard and narrator

- Scrolling on a touchpad turns the pages one by one instead of racing through them.
- The mouse wheel moves a text too long for its page, such as Applied Energistics 2's description of growing certus quartz, while the cursor is on it. Beside it, the wheel still turns the page.
- Clicking a tab takes the cursor out of the search, so the inventory key closes the screen again.
- Clicking an item in the book makes the click sound, as every other button does.
- The narrator reads what is under the cursor in the book, as it does in vanilla's: items, tabs, buttons and the ingredients of a recipe.
- The Tab key reaches the recipe book button and moves on from it, and Enter opens the book.

### Other mods

- A panel that opens beside a mod's screen while the book is open, such as the crafting tab of a Sophisticated Backpack, no longer runs off the window where there is room for it. Before, you had to close and reopen the screen.

### Bookmarks and progress

- When a server adds Craftbound, its players keep the recipes they had already unlocked.
- Bookmarks and remembered variants of a friend's LAN world or a Realm are no longer lost when it gets a new address, which happens nearly every time it opens. Without Craftbound on that server, the unlocked recipes stay as well. What was saved before the update comes along only if the world still opens at the same address.

### Unlocking recipes

- Opening a furnace, a brewing stand or any other station now unlocks its recipes, even if somebody else placed it. Before, you had to hold one yourself.
- With Just Enough Resources installed, a new player's book no longer starts out listing hundreds of items from mob drops, chests and world generation. An item you have held shows where it comes from.
- Items a mod only describes on an information page, such as the wild crops of Farmer's Delight, now show in the book once you have held one.
- The New Recipes Unlocked message no longer pops up for things the book does not list, such as a shield with a banner on Minecraft 1.21.4 and later or Mekanism's chemicals.
- Picking up a new item in a large modpack makes the game stutter less, most of all before you bind a Bookbinder's Lens.
- Items made by Create's Sequenced Assembly, such as train tracks and precision mechanisms, now unlock only once you have held every machine the sequence needs. Before, the ingredients alone were enough.

## 0.1.9

The book follows your progress again with current JEI versions, searches the way JEI does, and gets a lighter recipe page. It also opens beside more modded screens and no longer crashes with several mods.

### Recipes and pages

- Recipes now show on a light page like vanilla's crafting screens, without the gray card around them. Wide recipes such as Create's have more room, and the category's name, such as Crafting or Mixing, stands above the recipe.
- The arrow beside a recipe's name goes back to the recipe you came from, on the tab and page you left it, as in JEI. From the first recipe it goes back to the items.
- Pages now go round, for the arrows and the mouse wheel alike: past the last page comes the first.
- The book remembers whether it is open and whether it lists only what you can make after you leave the world, separately for crafting, furnaces, blast furnaces and smokers.
- In a window too narrow for both the book and the screen, placing a recipe closes the book to show the filled grid, and Esc closes only the book.
- The book keeps its recipe, page and tab when you resize the window or close and reopen the book, and no longer reloads every item each time.
- Items hidden in JEI no longer show in the book either.

### Search

- The search understands JEI's syntax: `@create` lists one mod's items, `#logs` searches tags, `$armor` searches tooltips, `-oak` leaves matches out, and `iron|gold` finds either. These searches follow JEI's search settings and show only the matching items, not what they are used to make.
- Names are found by their words in any order: `planks oak` finds Oak Planks. Quotes search for an exact phrase, and a space at the end no longer hides everything.
- The chat key (T) puts the cursor into the search.
- Typing a search or switching the craftable filter now starts at the first page of results.

### Placing recipes

- The greyed place button now says why it will not place a recipe, and pointing at it marks the missing items. It also shows for recipes too large for the inventory's 2x2 grid.
- The red slots and the craftable filter now follow what you move into or out of the crafting grid by hand, or a furnace with a number key.
- Worn armor, the offhand and the item on the cursor no longer move a recipe to the front that the place button then refuses. Both now count your main inventory and the crafting grid.
- An ingredient you have only damaged, enchanted or renamed is now marked as missing, as grids and furnaces are never filled with it.
- With the `doLimitedCrafting` game rule on, the book only marks as craftable and places the crafting recipes you have unlocked. On the others, the place button is greyed out and says so.
- Filling the grid from the book no longer teaches you the recipe in the vanilla recipe book.
- On a server without Craftbound, the place button says when you have not unlocked a recipe. On Minecraft 1.21.4 and newer it now also works there, for the recipes you have unlocked.

### Explanations in the game

- The Bookbinder's Lens says in its tooltip what it does and how to use it. Once it is bound, pointing at the recipe book button says how to take it out again.
- An item with several variants, such as planks, says so in its tooltip.
- Pointing at a recipe's category tab names the blocks its recipes are made in, leaving out those you have not discovered yet.
- On a furnace, blast furnace or smoker, the filter button says Showing Smeltable, Blastable or Smokable, as in vanilla's book.

### Other mods

- The book now opens on machines whose mod gave them a recipe book of their own, such as Farmer's Delight's cooking pot, and beside modded crafting grids that never had one, such as the crafting tab of Mekanism's robit.
- The first Mekanism screen you open no longer hides behind the open book, tabs on the right of a mod's screen stay in the window, and the book's button no longer hides under a mod's toolbar.
- A modded crafting screen no longer loses a button of its own that is the size of the recipe book's.
- With Applied Energistics 2, a new player's book no longer starts out listing certus quartz buds. A recipe that uses nothing up now unlocks with what it works on, budding quartz in this case.
- A Create update that no longer fits the book now switches off only the book's Create features instead of crashing the game.

### Fixed crashes and stutters

- Machines that act like a player, such as Applied Energistics 2's Molecular Assembler or a Create Deployer holding a Bookbinder's Lens, no longer crash the server or the world.
- Opening a recipe with a slot that a mod leaves blank for part of its cycle no longer crashes the game.
- Picking up a new item in a large modpack no longer makes the game stutter as much.

### Fixed progress and unlocks

- With current JEI on Minecraft 1.21.11, the book no longer shows a new player netherite gear and other smithing recipes. Any mod's recipe that uses a newer JEI feature could show up too early in the same way.
- On Minecraft 1.21.4 and newer, a recipe that asks for an item with particular contents, such as one kind of potion, waits for that exact item, as it already did on 1.21.1.
- Recipes you unlock while the book is open show up in it at once, and the book picks up recipes again after `/reload`.
- Joining a world no longer announces recipes you had already unlocked, and unlocks are worked out afresh in each world.
- An item whose only recipe the book cannot fully read now shows up once you have what it is made from, instead of staying hidden for good.
- Dying as a spectator no longer loses the Bookbinder's Lens bound into your book.

### Fixed worlds and saved data

- Bookmarks and remembered variants now belong to the world's save folder instead of its name, so two worlds with the same name no longer share them and renaming a world keeps them. The first world of a name you open after the update takes over what was saved under that name.
- A world from Minecraft 1.21.5 or older keeps each player's obtained items and Bookbinder's Lens when it is opened on 1.21.8 or newer.
- Fluid bookmarks survive a restart.
- Playing a world without some of your mods no longer erases the variants remembered elsewhere, and those from a removed mod come back when you install it again.
- When one of the book's config files cannot be read in full, it is kept beside the original as a `.corrupt-` copy instead of being overwritten.

### Other fixes

- On Minecraft 1.21.4 and newer, items sit on their right tab from the start of a new world, blocks made in a blast furnace sit on Building Blocks as on 1.21.1, and the craftable filter and the red slots no longer miss recipes the vanilla book has not unlocked yet.
- On Minecraft 1.21.4 to 1.21.10, and on 1.21.1 with an older JEI, the place button on a smithing table no longer vanishes after it fills the table. It also counts what you hold in the last hotbar slot.
- In creative mode on Minecraft 1.21.4 and newer, the book fills the crafting grid even when the inventory has no room for what the grid held.
- JEI's shapeless marker no longer appears on recipes in the book with current JEI on Minecraft 1.21.1.
- A wide toast on show while you open a screen no longer pushes the book to the left and narrows it.
- A click right after the book changes lands on what the book shows, not on what it showed a moment before.
- A newly unlocked item with variants no longer finishes its highlight early while its variants panel is open.
- On Minecraft 1.21.10 and newer, the search keeps emoji and other special characters.
- Each download names only the Minecraft version it is made for, so NeoForge reports a mismatch at startup. The 1.21.10 download no longer claims to run on 1.21.11.

## 0.1.8

- The back button above a recipe now reads "Items" with a capital letter, like vanilla's titles.
- When the window is too narrow for the book beside a screen, at a large GUI scale for example,
  the book now opens over the screen, as vanilla's does, instead of running off the window's
  edge.
- Beside a taller screen, such as Create's stock keeper or a storage terminal, the book now grows
  taller to match and shows more items per page.
- The book now keeps clear of buttons and panels that other mods draw left of their screens,
  such as storage terminal toolbars, backpack upgrade slots and the Curios slot panel.
- Where a screen has no place for the book's button, such as Create's stock keeper, the open book
  now carries the button in its bottom-left corner. The book sits right beside the screen instead
  of leaving a gap for the button. The brewing stand keeps the button inside its own window, as the
  crafting table does.
- Clicking the book with an item on the cursor no longer throws the item out of the inventory.
- Buttons that other mods add to the inventory no longer stay behind when the book opens.

## 0.1.7

- The book now opens on screens that take recipes from JEI but have no recipe book of their
  own, such as Create's stock keeper, storage terminals, the brewing stand and the smithing
  table. Its button sits just left of the screen. Where JEI could move a recipe into the
  screen, the book's place button does the same: in the stock keeper it adds the recipe to the
  order. A greyed-out button says why, and clicking it marks what the stock is missing.
  In the stock keeper, the craftable filter shows what its stock can be crafted into, and
  placing a recipe already in the order raises its amount.
- The book's search now shares its text with JEI, so mods that sync their search with JEI stay
  in sync with the book. Typing in the book updates the stock keeper's search, and the other
  way around.
- Right-click the book's search field to clear it.
- The bookmark and place buttons now use shaded icons in vanilla's style: a gray or gold
  ribbon, and an arrow into a crafting table.
- On a narrow window the recipe panel now narrows to keep its ribbons and the screen beside it
  in view. Before, the ribbons sat against the screen edge.
- Above 1.21.1, the place button no longer offers a 3x3 recipe in the inventory's 2x2 grid.
  Placing one used to lay out only part of the recipe and pull its ingredients out of your
  inventory. The craftable filter now also leaves these recipes out.
- Items sitting in a furnace, smoker or blast furnace no longer count as yours. Smelting raw
  iron no longer marks iron ingots as craftable, and ingots in the output slot no longer mark
  iron nuggets.
- Above 1.21.1, the craftable filter in a furnace, smoker or blast furnace only looks at that
  block's own recipes, not at crafting recipes.
- Ponder's index and category pages now only list what you have held, the same rule the book
  already used for its own entries. Before, you could open the scenes of every machine whose
  recipe you had unlocked.
- Create's mixing, packing and brewing categories now unlock with the Mechanical Mixer or
  Mechanical Press, and deploying with the Deployer. Holding a Basin or a Depot alone no longer
  opens them.
- The bookmark button now bookmarks what the shown recipe makes. Before, it bookmarked the item
  you opened, so after moving on to a recipe that uses that item, the button still showed it as
  bookmarked.
- With the book open, the book and the inventory now sit centered on the screen. Before, the
  pair sat a little to the right.
- Newer JEI releases no longer show their bookmark and config buttons in the bottom corners.
- Shift-click an item in the book to fill the crafting grid or furnace with as many crafts as
  your inventory allows. If you cannot make the item right now, the click opens its recipes as
  before.
- An item's recipes now open on the tab of the block you are using. In a furnace, copper ingots
  open on smelting rather than on crafting from nuggets.
- A newly unlocked recipe stops waiting to play its highlight once you have seen it in a recipe
  view. Before, the item still played it when you later found it in the book.
- Search now also finds what you can make from the items you name. Type "oak log" and the book
  lists items named oak log first, then what you craft from them, such as planks. This works for
  items no recipe makes, which the book does not list on their own.
- Newer JEI releases no longer stamp a "#" on recipe slots that accept several items, and holding
  shift over a recipe's result no longer shows its recipe id.
- Variants share one slot in the book, as in vanilla's recipe book: every chest boat, bed or wool
  color sits behind a single entry that cycles through them. Click it to pick one. Search for a
  single variant and it shows on its own.
- The lens no longer marks an item whose only news is another variant of a recipe you already
  see. Once one chest boat is in the book, the other boats stop being marked.
- On 1.21.10 and newer, double-clicking a word in the search field selects it, and shift-clicking
  extends the selection, as in vanilla's recipe book.
- Potions, tipped arrows and other items that come in many kinds now unlock one kind at a time.
  Before, getting a Spout unlocked the water bottle and with it every potion in the game. A recipe
  that asks for one potion now wants that potion, so a water bottle no longer counts as every
  potion, and searching a potion's name shows only what it is used for.
- Recipes filled from a fluid nothing can make, such as a Spout filling a Potion of Luck, stay
  hidden.
- A recipe slot that takes any of several ingredients now cycles only through the ones you have
  held. Mundane potion no longer shows a breeze rod or a cobweb you have never found. A slot where
  you have held none of them still shows them all, so the recipe still says what it needs.
- Click the greyed-out place button to see what a recipe is missing. The ingredients you do not
  have turn red, as in vanilla's recipe book.

## 0.1.6

- Downloads for every supported Minecraft version are now published together on GitHub, Modrinth
  and CurseForge. The 0.1.5 release stopped after only some versions reached each platform.

## 0.1.5

- Craftbound now runs on Minecraft 1.21.1, 1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11 and
  26.1.2, with a separate download for each. The book looks and behaves the same on all of them.
- Above 1.21.1 the book has no Create categories, because Create has no release for those
  versions yet. Nothing else is missing.
- Above 1.21.1, placing a recipe into the crafting grid from the book needs a server that also has
  Craftbound. On a server without it the place button stays greyed out, since the game no longer
  gives the client a way to ask for a recipe it has not already learned.
- Craftbound now requires Just Enough Items instead of refusing to run alongside it.
  Install the matching JEI release next to Craftbound. In exchange, mods that hard-depend on
  JEI now work in the same pack, and you get JEI's own screens alongside the book.
- JEI stays out of sight. Its item list, bookmark list and recipe screen do not appear, so
  the book remains the one place recipes are shown and nothing is spoiled ahead of time.
  Your JEI settings are left alone.
- The book itself is unchanged: the same recipes from the same mods, shown the same way.
- Tag listings no longer count as recipes. They treated everything sharing a tag as made from
  everything else in it, so a single block could reveal dozens of entries that then refused
  to open.

## 0.1.4

- Craftbound is now published on CurseForge as well as Modrinth. The 0.1.3 upload there
  did not go through.

## 0.1.3

- Craftbound is now published on CurseForge as well as Modrinth.

## 0.1.2

- The book no longer marks the items that would unlock more recipes until you upgrade it.
  Craft a Bookbinder's Lens (amethyst, copper and glass panes) and use it to bind it into
  your recipe book: the marks appear and the recipe book button shows the lens.
  Shift + right-clicking the recipe book button takes the lens back out if you want the
  hints gone again. Dying drops the lens with the rest of your things, so you can fetch it back and bind it
  again, unless keepInventory is on. On a server without Craftbound the lens cannot be
  obtained, so the marks show from the start as before. Servers can turn the whole gate
  off in the config.

- Ponder can no longer be opened from a book entry you have never held: the hold-to-ponder
  shortcut is simply absent on those. Items lying in chests, inventories and machines are
  unaffected, so anything you can actually see in the world can still be pondered.

- Tooltips in the book are quieter: they no longer name the mod an item or a recipe came
  from, no longer list the tag a slot accepts, and shapeless recipes are no longer marked
  in the corner. Tooltips inside a recipe are also drawn at full size instead of shrinking
  with the recipe.

- Updating Create no longer risks crashing the game. If a new version no longer fits
  Craftbound's Ponder integration, that integration turns itself off and the book keeps
  working.

- Craftbound can now be used on servers that do not have it installed. Such servers no
  longer refuse the connection, and progression keeps working: the client tracks the
  items you obtain itself and remembers them per server.
- On a server without Craftbound, placing a recipe into the crafting grid works for
  recipes your vanilla recipe book has already learned. The place button is greyed out
  for the rest instead of doing nothing when clicked.

## 0.1.0

First release.

- Replaces the vanilla recipe book with a restyled book: a searchable, paged browse
  grid covering items and fluids, category tab rail, and a craftable-only filter.
- Shows recipes from any mod through an embedded JEI runtime, discovered from every
  loaded mod rather than a fixed list, including Create's machine recipe categories.
- Adds a progression system: recipes stay hidden until their ingredients have been
  obtained, unlocks are gated on fluids and machine heat, and a toast announces newly
  unlocked recipes.
- Adds bookmarks with their own rail tab, a button that places the shown recipe into
  the open menu, and search aliases for items.
- Hides undiscovered items from Ponder.

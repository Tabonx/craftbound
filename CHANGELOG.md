# Changelog

## 0.1.9

- The book follows your progress again with current JEI versions. On Minecraft 1.21.11 it showed a
  new player netherite gear and other smithing recipes, and any mod's recipe that uses a newer JEI
  feature could show up too early in the same way.
- JEI's shapeless marker no longer appears on recipes in the book with current JEI on 1.21.1.
- Machines that act like a player, such as Applied Energistics 2's Molecular Assembler finishing a
  craft or a Create Deployer holding a Bookbinder's Lens, no longer crash the server or the world.
- The greyed place button now says why it will not place a recipe, as JEI's does, and pointing at it
  marks the missing items in the recipe. In the inventory, a recipe too large for the 2x2 grid now
  shows the greyed button too, instead of none.
- Crafting grids and furnaces are never filled with damaged, enchanted or renamed items, so the book
  now marks an ingredient you have only like that as missing.
- On Minecraft 1.21.4 to 1.21.10, and on 1.21.1 with an older JEI, the place button on a smithing
  table stays after it fills the table, instead of vanishing under the cursor and filling the log
  with errors. It also counts what you hold in the last hotbar slot.
- Dying as a spectator no longer loses the Bookbinder's Lens bound into your book.
- On Minecraft 1.21.4 and newer, items sit on their right tab from the start of a new world, and
  the craftable filter and the red slots no longer miss what your items can make when the vanilla
  recipe book has not unlocked it yet.
- With the `doLimitedCrafting` game rule on, a crafting recipe you have not unlocked no longer
  shows as craftable on Minecraft 1.21.1 either.
- A recipe now shows on a light page like vanilla's crafting screens, without the gray card around
  it, so wide recipes such as Create's have more room.
- The name of the recipe's category, such as Crafting or Mixing, now stands above the recipe.
- The arrow beside a recipe's name goes back to the recipe you came from, on the tab and page you
  left it, as in JEI. From the first recipe it goes back to the items.
- The book's search now understands JEI's search syntax: `@create` lists one mod's items,
  `#logs` searches tags, `$armor` searches tooltips, `-oak` leaves matches out, and `iron|gold`
  finds either. JEI's search settings apply to these searches too. They show only the matching
  items, not also what they are used to make.
- Searching the book by name now works word by word, as in JEI: `planks oak` finds Oak Planks, a
  space at the end no longer hides everything, and quotes search for an exact phrase.
- The Bookbinder's Lens now says in its tooltip what it does and how to use it. Once it is bound,
  pointing at the recipe book button says how to take it out again.
- An item with several variants, such as planks, now says so in its tooltip, as in vanilla's book.
- Pointing at a recipe's category tab now names the blocks its recipes are made in, such as Furnace
  or Blast Furnace. Blocks you have not discovered yet are left out.
- On a furnace, blast furnace or smoker, the filter button now says Showing Smeltable, Blastable or
  Smokable, as in vanilla's book.
- The chat key (T) puts the cursor into the book's search, as in vanilla's recipe book.
- The book's pages now go round, for the arrows and the mouse wheel alike: past the last page comes
  the first, as in JEI.
- In a window too narrow for both, where the book covers the screen, placing a recipe now closes the
  book to show the filled grid, and Esc closes only the book, as in vanilla.
- Whether the book is open, and whether it lists only what you can make, is now remembered after you
  leave the world, separately for crafting, furnaces, blast furnaces and smokers, as vanilla's recipe
  book does.
- Items hidden in JEI no longer show in the book either.
- Filling the crafting grid from the book no longer teaches the player the recipe in the vanilla
  recipe book. With the `doLimitedCrafting` game rule on, the book only fills the grid with
  recipes the player has unlocked.
- In creative mode on Minecraft 1.21.4 and newer, the book fills the crafting grid even when the
  inventory has no room for what the grid held, as vanilla's recipe book does.
- A world from Minecraft 1.21.5 or older keeps each player's obtained items and Bookbinder's Lens
  when it is opened on 1.21.8 or newer.
- Each download of the mod now names only the Minecraft version it is made for, so NeoForge
  reports a mismatch at startup instead of the game failing later. The 1.21.10 download no longer
  claims to run on 1.21.11.
- Bookmarks and the item variants the book remembers, such as which potions you have held, now
  belong to the world's save folder instead of its name. Two worlds with the same name no longer
  share them, and renaming a world keeps them. What a world had under its old name goes to the
  first world of that name opened after the update.
- Fluid bookmarks now survive a restart.
- Playing a world without some of another world's mods no longer erases that other world's
  remembered item variants, and variants from a removed mod come back when it is installed again.
- When one of the book's files in the config folder cannot be read in full, it is now kept beside
  the original as a `.corrupt-` copy instead of being overwritten with what could be read.
- On Minecraft 1.21.4 and newer, a recipe that asks for an item with particular contents, such as
  one kind of potion, now asks for that exact item before it unlocks, as it already did on 1.21.1.
- A modded crafting screen with another button the size of the recipe book's no longer loses that
  button in place of the recipe book's.
- A recipe now counts as one you can make, for listing it first and for the place button alike,
  from the same items: your main inventory and the crafting grid. Worn armor, the offhand and the
  item on the cursor no longer move a recipe to the front that the place button then refuses.
- An item whose only recipe comes from a mod the book cannot fully read now shows up once you have
  what it is made from, instead of staying hidden for good.
- The book picks up recipes again after JEI reloads them, such as after `/reload`, instead of
  showing the old ones until the screen is opened anew.
- Recipes you unlock while the book is open now show up in it at once. Before, the unlock toast
  could notice the change first and leave the open book on its old list.
- Joining a world no longer announces every recipe you had already unlocked when the server's
  record of your items arrives a moment after the recipes.
- Unlocks are worked out afresh in each world you join, even when two worlds have seen the same
  number of items.
- A search using JEI's syntax, such as `@create`, now also finds items a mod adds while the game
  runs.
- On Minecraft 1.21.4 and newer, blocks made in a blast furnace now show on the Building Blocks
  tab instead of Miscellaneous, as they do on 1.21.1.
- A Create update that no longer fits the book now switches off only the book's Create features,
  such as the stock keeper and basin heat, instead of crashing the game.
- The book keeps the recipe it shows, its page and its tab when the screen beside it is laid out
  again, as happens on resizing the window or closing and opening the book. It also no longer
  reloads every item each time.
- Typing a search or switching the craftable filter now shows the first page of results, as
  vanilla's book does, instead of keeping the page the grid was on.
- A click right after the book changes, such as the first click on a recipe you just opened or on
  the place button as it appears, now lands on what the book shows instead of what it showed a
  moment before.
- A newly unlocked item with variants no longer finishes its highlight early while its variants
  panel is open.
- On Minecraft 1.21.10 and newer, the book's search keeps characters outside the basic plane, such
  as emoji, instead of mangling them.
- The book now opens on machines whose mod gave them a recipe book of their own, such as Farmer's
  Delight's cooking pot. The button there did nothing before.
- The book now also opens beside modded crafting grids that never had a recipe book button, such as
  the crafting tab of Mekanism's robit.
- The book's button no longer hides under a mod's toolbar or tabs the first time you open that
  mod's screen.
- The first Mekanism screen opened with the book already open now shows beside the book instead of
  hiding behind it.
- Tabs a mod draws on the right of its screen, such as Mekanism's, now stay in the window while the
  book is open.
- A wide toast on show while you open a screen, such as the warning about chat after joining some
  servers, no longer pushes the book to the left and narrows it.
- With Applied Energistics 2, a new player's book no longer starts out listing certus quartz buds.
  A recipe that uses nothing up now unlocks with what it works on, budding quartz in this case.
- With the `doLimitedCrafting` game rule on, the place button is now greyed out for a recipe you
  have not unlocked and says so, instead of doing nothing.
- On a server without Craftbound, the greyed place button now says when it is because you have not
  unlocked the recipe. On Minecraft 1.21.4 and newer, the button now works on such a server for the
  recipes you have unlocked. Before, it was always grey.
- The book's colors and its craftable filter now follow what you put into the crafting grid or take
  out of it by hand, and what you move into or out of a furnace with a number key. Before, they
  stayed as they were until something else changed.
- Opening a recipe with a slot that a mod leaves blank for part of its cycle no longer crashes the
  game.
- Picking up a new item in a large modpack no longer makes the game stutter as much while the book
  works out what it unlocks.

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

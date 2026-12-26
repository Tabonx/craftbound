# Recipe Book UI: design intentions

Living design doc for Craftbound's reworked recipe book. Captures the settled UX model so
implementation stays aligned. Update this when a decision changes.

## Goal

One recipe book that looks Minecraft-native and unifies **vanilla crafting** and **Create
machine recipes** (mixing, crushing, smelting, …) in a single place. It must not overlay or
replace the whole screen. It lives alongside the inventory the way the vanilla recipe book
does.

## The problem with the "two books" approach

A common existing design uses two separate books: one vanilla crafting book, and a second
book/interface for machine recipes. That splits recipes **by mechanism** (crafting vs.
machine), which forces the player to already know the mechanism before they look. People think
**by result item** ("how do I get brass?"), so they end up hunting through both books.

**Unifying principle:** browse by output, then reveal *every* way to make it, with vanilla and
Create as peers. The recipe mechanism is a sub-navigation within one item, never a top-level
split.

## Settled model

### Entry & framing
- A **single book button** replaces the vanilla recipe-book toggle. `RecipeBookComponentMixin` keeps
  vanilla's own book hidden everywhere.
- The book opens as a panel to the **left of the inventory**; the inventory stays fully visible
  and usable.
- **Height follows the screen beside it.** The book is never shorter than vanilla's (166) and
  grows a grid row at a time to match a taller screen, such as a stock keeper or a storage
  terminal that sizes itself to the window. In the browse state the width stays at the vanilla book
  width. In the recipe state the panel **grows left to fit the shown recipe**: JEI's category drawables have fixed horizontal layouts, so wide
  multi-step recipes (e.g. Create sequenced assembly) would otherwise scale down to be unreadable.
  The right edge stays anchored beside the inventory; growth is clamped so the left edge and the
  protruding tab rail stay on-screen. A recipe still wider than the clamped width scales down.
  JEI's information pages are only text, so `InformationPage` lays them out for the page's size instead,
  with the item in the header where other recipes have their place button.

### Two states in one column
The book is a single vanilla-width column with two swappable states:

1. **Browse**: a search box and a scrollable grid of output items (like the vanilla book).
   Never-crafted items keep the progression tint (see below).
2. **Recipe**: clicking an output **replaces the grid in the same column** with how that item
   is made, on a light page titled with the recipe's category. A **back arrow** returns to the
   recipe this one was opened from, as in JEI, and from the first one to the browse grid.
   The page is wider than vanilla's, but its frame is not stretched and its controls keep their
   distance from the edges. A category's name too long for the header is cut, and hovering it shows
   what its tab's tooltip does.

The book keeps what it shows, the tab, the page and an open recipe, for as long as its screen stays
open, through every time that screen is laid out again: toggling the book, resizing the window,
making room for a mod's side panel. A screen opened anew starts from the grid's first page, like
vanilla's, and a recipe built before JEI reloaded is closed rather than shown on. Whether the book
is open, and whether it lists only what can be made, is kept in vanilla's own recipe book settings:
the server saves them with the player, for each kind of station apart. A screen without a recipe book
of its own shares the crafting ones.

In code, `RecipeBookWidget` is the shell: it lays out the page and pager both states share and
routes input. `BrowsePanel` and `RecipePanel` are the two states, both `BookPanel`s with their own
rail and paging, and `PlaceControl` owns the place button in the recipe state. `BookState` is what
one screen shows and lives in the client session through `ScreenScoped`; `BookSession` reads
and writes those settings.

A right click asks the other way round: what the item is used for. As in JEI that includes what is made
in it, so a machine that is no ingredient itself still shows its recipes. The recipes the item goes into
come first, ranked like any others. The rest may be a whole category of thousands, so it keeps JEI's
order and each recipe is laid out only once shown.

The wheel turns the page, one per notch, however small the parts a touchpad sends it in. Over a part of
a recipe that takes the wheel itself, such as JEI's scroll box for a long text, it goes there instead.

The narrator reads what the cursor is on, as in vanilla's book: an entry, a tab, a button, an ingredient.
`PendingTooltip` carries those words beside the tooltip. The Tab key stops at the toggle and passes the
book by, as vanilla's does.

There is **one predictable behavior**: click → show the recipe. Nothing is ever filled into the
open screen unless the player asks for it, with the place button (see below) or a shift-click on an
item.

### Recipe methods = left rail
When an item has more than one recipe, each method is a **tab on a left rail** that protrudes
from the panel, mirroring vanilla's category tabs. Vanilla crafting and Create machines appear
as peers here. This rail *is* the unification.

- Rail tabs are badged with each recipe **category's icon** (crafting table, furnace, blast
  furnace, Create crushing wheels, mechanical mixer, …).
- If methods overflow the visible height (6 tabs on a vanilla-height book, more on a taller one),
  the rail **pages with an arrow at each end**, vanilla's from its resource pack list, shown only
  where there is more to scroll to.
  The active selection persists across pages, like vanilla.

### Recipe order within a method
JEI hands recipes over in the order Minecraft hashed them into its recipe map, which is arbitrary and
shifts whenever recipes are added or removed. `RecipeOrder` ranks the ones the player can make
right now first (stable sort, so everything else keeps its relative order), judged from the
recipe's own JEI input slots so it works for Create categories as well as vanilla ones. It is
computed once, when the recipe is opened: re-ranking live would make recipes jump under the cursor.
Counts are ignored: this ranks recipes, it does not promise the craft fits. "Can make" is judged
from the same items the place button counts, `PlayerItems.craftingPool`: the main inventory and a
crafting grid, never armor, the offhand or the cursor. A recipe ranked first is then one the button
would place.

### Per-method recipe body
Every recipe kind, vanilla crafting and Create/machine alike, is rendered the same way: by
hosting the recipe's **JEI `IRecipeCategory` drawable** inside the body rect (reusing JEI's and
Create's registered renderers rather than reimplementing them). The drawable is scaled to fit the
body; the panel first grows wider (see framing) so wide recipes need little or no shrinking. One
path covers every category, including fluids.

## Why JEI
JEI is a required dependency. It is what knows every mod's recipes: any mod with JEI support shows
up in the book without being named in our source, because `CraftboundJeiPlugin` is an ordinary
`@JeiPlugin` and JEI hands it the runtime like any other. We reuse two things from it, Create's
`IRecipeCategory` renderers and JEI's ingredient drawables, and render them into **our own small
rectangle** inside the book instead of calling JEI's full-screen `RecipesGui`.

JEI is used as the recipe backend, not as a second interface, so its own UI is kept off screen.
This matters for progression rather than for taste: JEI's views show the whole pack at once, which
is the opposite of a book that reveals things as they are found.

It takes three pieces, ordered by how well each survives a JEI update:

- `JeiOverlayHider` registers a global gui handler claiming the whole screen. JEI shows a list only
  where it has room, so this hides the ingredient list and the bookmark list through the api alone,
  without touching the player's JEI settings.
- `JeiScreenBlocker` cancels JEI's recipe screen as it opens, on NeoForge's `ScreenEvent.Opening`.
  The show-recipe and show-uses keys work off whatever the cursor is over, inventory slots
  included, and JEI's key mappings are read-only in the api. The screen is matched by class name,
  so JEI stays off the compile classpath.
- The mixins in `client/jei/mixin` are the only part with no api behind it. JEI draws its two corner
  buttons whenever the screen is valid, outside the check for whether its lists have room, so no
  amount of denying it space will hide them. `JeiOverlayMixin` cancels the single call that draws
  everything JEI puts on a screen, and `JeiInputMixin` turns away the clicks that would otherwise
  land on buttons that are no longer drawn. `ShapelessIconMixin`, `CandidatesBadgeMixin` and
  `MissingSlotMixin` adjust how a recipe draws inside the book (see below).

`craftbound.jei.mixins.json` is deliberately not `required`. A JEI that renamed these should bring
its own interface back, never stop the game from loading.

Not everything JEI registers is a recipe. Its "Tag Info" entries take a whole tag in and hand the
same tag back out, which read as recipes make every member of a tag reachable from any other, so
one dirt block would reveal everything sharing a tag with it. `BookCategories` is the single answer
to which categories the book is about, and both the display and the progression index ask it: a
category counted by one and not the other is exactly what puts an entry in the book that cannot be
opened.

Only JEI's api artifacts are on the compile classpath, so reaching for a JEI internal is a compile
error. That is deliberate: the api is the surface JEI keeps stable across Minecraft versions and
loaders, and staying on it is what makes a port to another version a matter of the mixins and the
vanilla recipe plumbing rather than of JEI.

One internal is still unavoidable. JEI's shapeless marker has no api to suppress it, so
`client/jei/mixin/ShapelessIconMixin` names `mezz.jei.library.gui.recipes.ShapelessIcon` as a string
and hides it only while `BookRecipeRender` says the book is the one drawing, leaving JEI's own
screens as JEI drew them.

## Obtained items
`ObtainedItemsTracker` records every item the player has ever held into the synced
`OBTAINED_ITEMS` attachment (`ObtainedItems` / `CraftboundAttachments`). An item counts as obtained
however it was acquired, whether mined, looted or traded, not just crafted. This one set backs both the
progression tint and progressive unlocking below.

Craftbound is optional on the server. Without it nothing syncs, so `ClientObtainedItems` sweeps the
inventory on the client at the same interval and stores the result per world in
`config/craftbound-obtained.json`. That file still counts once the server gets Craftbound, joined with
what the server records, so its players keep what they had unlocked.

**Opening a station counts as having held it**, or a player using somebody else's furnace would never
see smelting. A station is any block JEI lists as a category's workstation. The client goes
by the block the player looks at while a menu is open, since it is not told which block a menu belongs
to, and tells the server, which records it like a held item. It keeps it in its own file only where the
server has no Craftbound, or one too old to be told.

Once the book carries the Bookbinder's Lens, the browse grid marks an item when obtaining it would
unlock recipes the book still hides. The mark is the slot sprite: `craftbound:recipe_book/slot_*`,
a copy of vanilla's with a gold corner, and the item's tooltip says what it stands for. Vanilla's own
recipe book is never shown, so its slots stay as they are.

## Progressive unlocking
The book starts nearly empty and grows as the player plays, instead of showing every recipe in the
pack on day one. A recipe is **unlocked once everything it is made from has been obtained**. Logs
reveal planks, planks reveal sticks, and the chain carries across mechanisms: no Mechanical Mixer
in hand means no mixing tab and no mixing recipes anywhere.

- **Locked means hidden**, not greyed. Locked items are absent from the browse grid and from search;
  locked recipes are absent from an item's rail, and a category with nothing left drops off entirely.
- **An empty book says why.** Until something is unlocked, the grid tells the player to pick up items.
  When JEI has no recipe of the game at all, the server did not send any, and the grid says that JEI
  is missing there. A search, a filter or a tab that finds nothing stays blank, as in vanilla.
- **Unlock state is derived, never stored.** The obtained set only ever grows, so anything unlocked
  stays unlocked without a second thing to persist and keep in sync. Everything is computed
  client-side from the obtained set, which the server sends whenever it grows.
- **A slot's alternatives are one requirement.** "Any planks" is satisfied by any one of them, which
  is why the index keeps slots apart instead of flattening a recipe to a list of ingredients the way
  JEI's own `IngredientSupplierBuilder` does. A slot with no item alternatives (a fluid) cannot be
  judged and never locks a recipe, the same convention `RecipeOrder` uses.
- **`minecraft:crafting` is exempt from category gating** by default. Gating it on owning a crafting
  table strands a new player, who needs the crafting category to find out how a table is made.
- A recipe the index cannot read by posing as JEI's layout builder is read off the layout JEI makes
  itself, and judged like any other. This happens when a newer JEI asks the builder for something
  Craftbound does not know yet.
- **A recipe that lists no inputs is judged on its catalysts.** AE2's quartz buds grow on budding
  quartz, which it lists only as a catalyst, and counted as unlocked from the start. A catalyst no
  recipe makes is left unjudged: it is often a block that cannot be picked up, such as budding
  amethyst. Beside inputs a catalyst never counts, since the category is gated on its machines
  already.
- **A page is not a recipe.** What a mob drops or a chest holds, as Just Enough Resources lists it, has
  neither an input nor a station, at most a catalyst no recipe makes. A mod's information page makes
  nothing. Such a page unlocks no item, but lists each one it is about once the player has held it.

### Requirements a category hides
Create's basin recipes need a heat source under the basin, but `BasinCategory` paints that in
`draw()` rather than declaring it as a slot, so the generic walk cannot see it, and lava looked
makeable the moment its ingredients were in hand. `progression/create/HeatRequirement` turns a heat
condition into **extra input slots** (heated → Blaze Burner; superheated → Blaze Burner *and* Blaze
Cake, as two slots, since a burner alone only reaches "heated"), which is exactly what a heat source
is: another thing you must have obtained. `Unlocks` stays free of any Create knowledge: the index
builder asks `client/integration/Integrations` for each recipe's hidden requirements, and Create's answer comes
from `client/create/CreateIntegration`.

### Machines a category does not name
Create's sequenced assembly names no workstation, so its category would never be gated. The
integration names the machines of each recipe's steps instead, and all of them must be held: train
tracks wait for the Deployer and the Mechanical Press. `gateCategories` and `exemptCategories` apply to
them as to any workstation.

### Companion catalysts
Create lists the block a machine works on as a catalyst beside the machine: a basin under the mixer
and press, a depot and a belt under the deployer. Catalysts are alternatives, so a basin alone would
open mixing, packing and brewing before the player had either machine. `CatalystCompanions` drops
these companions from every category's catalysts, unless nothing else is left. The list is
`assets/craftbound/catalyst_companions.json`, which resource packs stack like a tag (`replace`
starts it over). It is a client asset rather than an item tag because a server without Craftbound
sends no tags of ours.

## Create is optional
Create is declared `optional` in `neoforge.mods.toml`, and the mod runs without it: the book is
built on JEI's plugin system, not on Create. Everything that names a Create or Ponder class lives in
`client/create`, and the rest of the book reaches it only through `BookIntegration`, the extension
point for what a mod adds beyond what it tells JEI: requirements a recipe hides from its slots, and
how to place recipes into and count stock from a screen the mod owns.

- `client/integration/Integrations` is the only place that asks whether a mod is loaded, and the one shared file
  that names `CreateIntegration` and `PonderIntegration`, so their classes are never resolved
  without them.
- Each integration has its own `IntegrationGuard` and wraps every call into the other mod's classes
  in it, and nothing else: the book's own code, and Create's JEI transfer handler reached through
  JEI, stay outside. The first `LinkageError` or `RuntimeException` from inside such a call switches
  that integration off with one log line, and the book carries on as it would without the mod. A
  failed call is never repeated, so a placement that broke halfway is not sent twice.
- `CreateIntegration` adds the basin heat requirement and binds the stock keeper: Create's own
  transfer handler places a recipe once, and the stock behind the keeper decides what the craftable
  filter shows.
- `PonderIntegration` registers the Ponder plugin and guards Ponder's filtering. Ponder is a mod of
  its own with its own versions, so a Ponder that no longer fits leaves heat and the stock keeper
  running, and the other way round.
- The mixins into Create and Ponder sit in `client/create/mixin` under `craftbound.create.mixins.json`,
  marked `"required": false` with `defaultRequire` 0, so Mixin skips them when Create is missing and
  an injector that no longer matches a changed Create is a warning rather than a crash.
- On Minecraft versions Create has no release for, the build drops `client/create` and its mixin
  config, and `Integrations` loses its one `//? if create` block.

Create is `compileOnly` for compiling and `localRuntime` for the dev client to load, so it never
reaches the published jar. `./gradlew :1.21.1:runClient -PnoCreate` drops Create, Ponder, Flywheel and
Registrate from that runtime classpath and starts a client without them, to exercise these paths.

Anything else a mod hides from its own layout stays invisible to progression, which errs towards
showing a recipe too early rather than stranding one.

### Fluids unlock transitively
Fluids can never enter an inventory, so they can never be "obtained". Left at that they would gate
nothing, and a Bar of Chocolate showed up before chocolate itself was reachable. A fluid input is
instead satisfied when **some unlocked recipe produces it**, which makes `unlockedOutputs` a
fixpoint rather than a single pass, since unlocking one recipe can unlock the next. Sugar and cocoa
therefore reveal the chocolate *and* the bar in the same breath.

Items keep the strict obtained rule; only fluids are transitive, precisely because they are the ones
that cannot be held.

Two things stop this from creating gates that never open:
- A fluid **nothing produces** (water) is left unjudged, exactly like a slot we cannot read.
- A fluid produced **only by recipes that also consume it** is likewise unjudged. Create's brewing
  both takes and makes potion fluid; treating that as produced would lock every brewing recipe
  behind a fluid with no way in (`RecipeIndex#bootstrappable`).

A fluid's **bucket** is folded into the slot's items, so having one in hand also satisfies the slot.
It only ever helps: judgeability is decided by the fluids, so a bucket never turns an ungateable
water slot into a gate.

`progression/UnlockKey` owns how outputs are named. Items are registry-level, ignoring counts and
components. Fluids carry a **subtype** as well: every Create potion is `create:potion`, so a
registry-only key let one unlocked brewing step reveal every potion in the game while each one's
recipes stayed locked, fluids you could see with nothing behind them.

The subtype has to come from `IIngredientHelper#getUid`. That is the only path reaching JEI's modern
subtype data, which is where Create's `PotionFluidSubtypeInterpreter` puts the potion type; its
legacy string counterpart, the one `getUniqueId` reads, returns `""`, so keying on that collapsed
the potions all over again.

### Unlock toast
Vanilla keeps unlocking recipes and toasting them even with its book forced hidden, which left two
notifications side by side, one pointing at a book the player does not have, disagreeing with each
other, since vanilla unlocks on its own rules rather than Craftbound's progression.
`client/screen/mixin/RecipeToastMixin` suppresses it, leaving one answer to "what did I just unlock?".

Obtaining an item that unlocks something pops vanilla's recipe toast in the top-right, using the same
`toast/recipe` sprite and same "New Recipes Unlocked! / Check your recipe book" strings, so it reads
as the popup players already know. `RecipeUnlockToast` re-implements it over items because
`net.minecraft`'s `RecipeToast` needs a `RecipeHolder`, which JEI-sourced machine recipes have no
equivalent of. `ProgressionToasts` polls on a client tick rather than leaning on the book's own
refresh: unlocks happen while the player is out mining, not while the book is open. The first state
with both the recipe index and the server's obtained set in is a silent baseline, and so is a new
index after JEI reloads: announcing everything already unlocked would bury the player in toasts on
every world join. What the grid does not list, such as Mekanism's chemicals, is not announced.

In the book the new entry swells once where it is first shown, and so does the tab of its
category, as in vanilla's, when the book opens and when the item is unlocked.

Layering: `progression/Unlocks` is the whole rule set as pure functions over
`RecipeIndex` / `RecipeNode` (plain ids and sets, unit-tested without the game).
`client/jei/RecipeIndexBuilder` + `SlotIngredientCollector` reduce every recipe JEI knows to that
data in one pass, running each category's `setRecipe` against a collector that builds nothing
drawable. The browse grid lists what that index says something makes, so producibility and unlock
state come from one walk. `client/progression/ProgressionCache` derives the unlocked set from the
index and the obtained set, and recomputes when either changes, judged by reference and size first
and by content only after one moved. Every change bumps its `version()`, and each reader, the open
book and the toast tick, compares that against the last version it acted on, so neither can take a
change away from the other. The lens marks cost the most and are only worked out once something draws
them. `client/jei` never asks progression directly: it takes a `RecipeGate`,
which the cache implements.

`client/session/ClientSession` holds everything the client keeps for one connection: the obtained and
held-variant tracking, the book upgrade, the stores in the config folder, the progression cache, the
book's catalogue and what the book shows on the open screen, which is dropped as that screen closes.
It begins at login and is dropped at logout, so no state carries from one world into the next.
`client/jei/JeiSession` holds the JEI runtime, and its generation moves on every start and stop,
which is how the index, the search cache and the book know to rebuild after a JEI reload.

`platform/CraftboundConfig` is a **server** config, so a pack decides the behaviour and every client agrees:
`enabled`, `rule` (`ALL_INPUTS` / `ANY_INPUT`), `gateCategories`, `exemptCategories` and
`gateHintsBehindLens`. Until it loads, every value is the default its spec declares.

## Place button
The recipe state carries a place button in the top strip, where the craftable filter sits while
browsing. It appears only on the tab matching the **open menu**, the plain crafting category, or the
smelting family for a furnace/smoker/blast furnace, for a recipe that fits the menu's grid, and is
greyed out while the ingredients are missing. At a furnace it shows a furnace, as vanilla's filter
there does. `PlaceRefusal` picks the reason its tooltip gives, in
JEI's words where JEI has them, and hovering the button marks the missing slots. A recipe too large
for the inventory's 2x2 grid gets the greyed button as well, to say so. Gating on the *category* and
not just on the recipe matters: Create lists ordinary shaped recipes again under its own "Automatic
Shaped Crafting" tab, where the recipe is meant for a mechanical crafter, so that tab offers no
button even though the same recipe does under Crafting.

Clicking sends `PlaceRecipePayload`, and `PlaceRecipeHandler` hands the recipe to
`RecipeBookMenu.handlePlacement`, the vanilla fill (shift places as many as possible). The player's
vanilla recipe book is left as it was: on 1.21.1, where the menu checks that book, a recipe the
player has not learned is added for the placement alone and removed after it (`PlacementAccess`).
Under `doLimitedCrafting` an unlearned recipe is not placed at all. A server without Craftbound gets
vanilla's own placement packet instead, which only covers recipes the vanilla book holds. In both
cases the client knows the answer beforehand, so the button greys out for the rest. From 1.21.4 the
vanilla book holds displays instead of recipes, and `VanillaPlacement` finds a recipe's by comparing
them.

A transfer handler may place a recipe although items are missing, as AE2's terminal does. JEI warns
of it by coloring its button. Here the button stays enabled, names the problem in its tooltip and marks
the slots while hovered. Shift-clicking an item whose first recipe would be placed only in part opens
the item instead, so nothing is left out unannounced and no other recipe is taken in its place.

All of this is for vanilla's four recipe book types. A menu with a book type a mod added, such as
Farmer's Delight's cooking pot, is filled through the mod's JEI transfer handler like any screen
without a recipe book.

## Bookmarks
The left rail carries recipe categories while a recipe is open and **bookmarks while browsing**,
where the rail would otherwise be empty; `BookRail` owns the geometry, paging and hit-testing for
both, and `RailLayout` is the pure paging math behind it. A bookmark stores JEI's own ingredient
identity (`<type uid>|<ingredient uid>`), so items and fluids work alike and a bookmark survives
restarts; it resolves against the ingredients the book already loaded, and one whose mod is gone
just doesn't resolve rather than being deleted.

The rail carries **one** ribbon tab, present once something is bookmarked, and clicking it switches
the grid between everything and the bookmarked items. The bookmarked items are then browsed
exactly like any others: same slots, same tints, same paging, same click-to-open, with search and
the craftable filter still applying on top. Bookmarking itself is the ribbon button in the recipe
view's header, left of the place button; the same button clears one. Storage is
`config/craftbound-bookmarks.json`, keyed per save (its folder), per server (its address) and per
Realm or world a player opened to LAN (its name, as its address rarely stays), and never touches the
server: bookmarks are a client convenience.

## Placement beside any screen
Mods draw past their screen's left edge all the time: AE2's toolbar, Refined Storage's side
buttons, Sophisticated Backpacks' upgrade column, Mekanism's tabs, Curios' slot panel. A book
docked against `leftPos` would cover them. Craftbound reads the areas mods already report to JEI
(`IScreenHelper.getGuiExclusionAreas`, with its own whole-window claim lifted) and keeps the book
left of them. `SideAreas` turns those areas into three numbers relative to the screen: how far its
elements reach left and right, and how far down the left side belongs to it (Create's stock keeper
claims the rows of its keeper). They are learned the first time a kind of screen is drawn, so that
first sighting lays the screen out once more, with the book closed too, since the toggle keeps clear
of them as well. The book's own widgets are taken out first: Mekanism reports every widget it finds
past its edge. A mod that reports nothing is invisible here, as it is to JEI.

They are read anew whenever the window is resized or the book toggled. In between, those on the right are
read on every tick, for a panel the player opens beside an open book, such as the crafting tab of a
backpack. Once it stops growing, the screen is laid out again if that moves anything. The layout cannot
swing: the room made only grows until the next resize or toggle, and what a mod reports differently
because of our own layout is not answered with another one. A window lying across the screen's edge, as
Mekanism's can be dragged, gets no room until the next resize or toggle. Neither does a panel opened on the left beside an open book,
which could leave the book no place but over the screen.

What reaches right only narrows the recipe panel, down to the browsing width. It never puts the book
over the screen, which would hide the whole screen for the sake of its tabs. Status effects and
toasts are not counted: effects adapt to the room there is, and toasts pass.

The screen is placed while it lays itself out, never moved afterwards, so every widget it and
other mods add follows it. A recipe-book screen asks its vanilla book (`updateScreenPosition`)
and `RecipeBookComponentMixin` answers; any other screen centers itself on the width it is told,
which `ContainerScreenLayoutMixin` sets. Which of the two it is goes by the screen
(`RecipeUpdateListener`), not the menu: Mekanism's robit has vanilla's crafting menu on a screen
without a recipe book. Opening and closing the book lays the screen out again.

When the window is too narrow for the book, its rail and the screen side by side,
`RecipeBookLayout` stops docking and does what vanilla does below 379 px: the screen stays
centered, is not drawn, and the book sits over it. Every click
then goes to the book. The threshold is `EDGE + rail + book + gap + imageWidth + EDGE`, so a 226 px
stock keeper needs 419 px and the inventory 369.

The toggle stays where the screen keeps it: vanilla's spot on a recipe-book screen, and the same
corner on a vanilla screen that has it free of slots, such as the brewing stand. Elsewhere it sits
left of the closed book's screen, and the open book carries it in its bottom-left corner, level with
the pager, so it never takes room between the book and the screen.

The book takes clicks before the screen does, anywhere in its own column, and the release that
follows. A screen would otherwise offer the click to its own widgets first, or read it as a click
outside itself and throw the carried item out.

## Trade-offs & open questions
- **Placement learns from JEI only.** A mod that draws past its edge without reporting it (Iron
  Furnaces' settings tab, Waystones' side buttons) gets covered by the book.
- **Only screens that take recipes get the book.** JEI's overlays are hidden on every screen, so a
  chest has no recipe lookup at all.
- **Recipes wider than the clamped panel** still scale down to fit, which is readable for most
  Create categories but tight for long sequenced assembly chains.
- **Category gating leans on the workstation being an item.** A category whose "machine" is not
  a held item cannot be gated, and falls back to being always unlocked.

package com.craftbound.progression;

import static com.craftbound.progression.Keys.key;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import net.minecraft.resources.ResourceLocation;

class UnlocksTest
{
    private static final String CRAFTING = "minecraft:crafting";
    private static final String MIXING = "create:mixing";
    private static final String AUTOMATIC = "create:automatic_shaped";

    private static final String ASSEMBLY = "create:sequenced_assembly";
    private static final ProgressionRules STRICT =
            new ProgressionRules(true, UnlockRule.ALL_INPUTS, true, Set.of(CRAFTING));
    private static final ProgressionRules LOOSE =
            new ProgressionRules(true, UnlockRule.ANY_INPUT, true, Set.of(CRAFTING));

    // Nothing unlocked yet and nothing produced anywhere: the baseline for slot-level assertions.
    private static boolean satisfied(ProgressionRules rules, List<InputSlot> slots,
            Set<ResourceLocation> obtained)
    {
        return Unlocks.inputsSatisfied(rules, slots, obtained, Set.of(), Set.of());
    }

    @Test
    void allInputs_needsEverySlotSatisfied()
    {
        List<InputSlot> inputs = List.of(items("minecraft:oak_planks"), items("minecraft:stick"));

        assertFalse(satisfied(STRICT, inputs, obtained("minecraft:oak_planks")));
        assertTrue(satisfied(STRICT, inputs, obtained("minecraft:oak_planks", "minecraft:stick")));
    }

    @Test
    void allInputs_slotWithAlternativesNeedsOnlyOne()
    {
        List<InputSlot> inputs =
                List.of(items("minecraft:oak_planks", "minecraft:birch_planks", "minecraft:spruce_planks"));

        assertTrue(satisfied(STRICT, inputs, obtained("minecraft:birch_planks")));
    }

    @Test
    void anyInput_needsOneSlotSatisfied()
    {
        List<InputSlot> inputs = List.of(items("minecraft:oak_planks"), items("minecraft:stick"));

        assertTrue(satisfied(LOOSE, inputs, obtained("minecraft:stick")));
        assertFalse(satisfied(LOOSE, inputs, obtained("minecraft:diamond")));
    }

    @Test
    void unjudgeableSlotsNeverLockARecipe()
    {
        List<InputSlot> unreadable = List.of(InputSlot.ofItems(Set.of()));
        assertTrue(satisfied(STRICT, unreadable, Set.of()));

        List<InputSlot> mixed = List.of(InputSlot.ofItems(Set.of()), items("minecraft:sugar"));
        assertFalse(satisfied(STRICT, mixed, Set.of()));
        assertTrue(satisfied(STRICT, mixed, obtained("minecraft:sugar")));
    }

    @Test
    void recipeWithNoInputsIsUnlocked()
    {
        assertTrue(satisfied(STRICT, List.of(), Set.of()));
    }

    @Test
    void aFluidNothingProducesIsNotAGate()
    {
        List<InputSlot> waterSlot = List.of(fluidSlot("minecraft:water", "minecraft:water_bucket"));

        assertTrue(Unlocks.inputsSatisfied(STRICT, waterSlot, Set.of(), Set.of(), Set.of()));
    }

    @Test
    void aFluidNothingMakesOrCarriesIsAGateThatNeverOpens()
    {
        List<InputSlot> luck = List.of(new InputSlot(Set.of(), Set.of(key("fluid|create:potion|luck"))),
                items("minecraft:glass_bottle"));

        assertFalse(Unlocks.inputsSatisfied(STRICT, luck, obtained("minecraft:glass_bottle"), Set.of(), Set.of()));
    }

    // A water bottle is a minecraft:potion too, yet a slot asking for a Potion of Strength wants
    // that potion and nothing else.
    // AE2's quartz buds grow on Budding Quartz, which it lists as nothing but a catalyst.
    @Test
    void aCatalystSomeRecipeMakesIsAGate()
    {
        List<InputSlot> budding = List.of(items("ae2:flawless_budding_quartz", "ae2:damaged_budding_quartz").asCatalyst());
        Set<UnlockKey> produced = Set.of(key("item|ae2:damaged_budding_quartz"));

        assertFalse(Unlocks.inputsSatisfied(STRICT, budding, Set.of(), Set.of(), produced));
        assertTrue(Unlocks.inputsSatisfied(STRICT, budding, obtained("ae2:flawless_budding_quartz"), Set.of(), produced));
    }

    @Test
    void aCatalystNothingMakesIsNotAGate()
    {
        assertTrue(satisfied(STRICT, List.of(items("minecraft:budding_amethyst").asCatalyst()), Set.of()));
    }

    @Test
    void aVariantSlotWantsThatVariant()
    {
        List<InputSlot> strength = List.of(new InputSlot(Set.of(), Set.of(), Set.of(key("item|minecraft:potion|strength"))));

        assertFalse(Unlocks.inputsSatisfied(STRICT, strength, obtained("minecraft:potion"),
                Set.of(key("item|minecraft:potion|water")), Set.of()));
        assertTrue(Unlocks.inputsSatisfied(STRICT, strength, Set.of(),
                Set.of(key("item|minecraft:potion|strength")), Set.of()));
    }

    @Test
    void aHeldVariantCountsAsAnInputButNotAsAnOutput()
    {
        RecipeIndex index = RecipeIndex.of(
                Map.of(CRAFTING, Map.of("arrow", new RecipeNode(CRAFTING,
                        List.of(new InputSlot(Set.of(), Set.of(), Set.of(key("item|minecraft:lingering_potion|strength")))),
                        Set.of(key("item|minecraft:tipped_arrow|strength"))))),
                Map.of());

        Set<UnlockKey> unlocked = Unlocks.unlockedOutputs(STRICT, index, Set.of(),
                Set.of(key("item|minecraft:lingering_potion|strength")));

        assertEquals(Set.of(key("item|minecraft:tipped_arrow|strength")), unlocked);
    }

    @Test
    void aProducedFluidGatesUntilItIsUnlocked()
    {
        List<InputSlot> chocolate = List.of(fluidSlot("create:chocolate", "create:chocolate_bucket"));
        Set<UnlockKey> produced = Set.of(key("fluid|create:chocolate"));

        assertFalse(Unlocks.inputsSatisfied(STRICT, chocolate, Set.of(), Set.of(), produced));
        assertTrue(Unlocks.inputsSatisfied(STRICT, chocolate, Set.of(),
                Set.of(key("fluid|create:chocolate")), produced));
    }

    @Test
    void aFluidsBucketAlsoSatisfiesTheSlot()
    {
        List<InputSlot> chocolate = List.of(fluidSlot("create:chocolate", "create:chocolate_bucket"));

        assertTrue(Unlocks.inputsSatisfied(STRICT, chocolate, obtained("create:chocolate_bucket"),
                Set.of(), Set.of(key("fluid|create:chocolate"))));
    }

    @Test
    void categoryIsGatedOnItsCatalyst()
    {
        Set<ResourceLocation> mixer = obtained("create:mechanical_mixer");

        assertFalse(Unlocks.categoryUnlocked(STRICT, MIXING, mixer, obtained("minecraft:stick")));
        assertTrue(Unlocks.categoryUnlocked(STRICT, MIXING, mixer, obtained("create:mechanical_mixer")));
    }

    @Test
    void exemptCategoryIsNeverGated()
    {
        assertTrue(Unlocks.categoryUnlocked(STRICT, CRAFTING, obtained("minecraft:crafting_table"), Set.of()));
    }

    @Test
    void categoryWithoutCatalystsIsNeverGated()
    {
        assertTrue(Unlocks.categoryUnlocked(STRICT, MIXING, Set.of(), Set.of()));
    }

    @Test
    void disabledRulesUnlockEverything()
    {
        RecipeIndex index = index();

        assertTrue(Unlocks.recipeUnlocked(ProgressionRules.OPEN, index,
                node(MIXING, List.of(items("create:brass_ingot")), key("item|create:brass_sheet")),
                Set.of(), Set.of()));
        assertEquals(Set.of(key("item|minecraft:oak_planks"), key("item|minecraft:stick"), key("item|create:brass_sheet")),
                Unlocks.unlockedOutputs(ProgressionRules.OPEN, index, Set.of()));
    }

    @Test
    void unlockedOutputsFollowTheObtainedChain()
    {
        RecipeIndex index = index();

        assertEquals(Set.of(), Unlocks.unlockedOutputs(STRICT, index, Set.of()));
        assertEquals(Set.of(key("item|minecraft:oak_planks")),
                Unlocks.unlockedOutputs(STRICT, index, obtained("minecraft:oak_log")));
        assertEquals(Set.of(key("item|minecraft:oak_planks"), key("item|minecraft:stick")),
                Unlocks.unlockedOutputs(STRICT, index, obtained("minecraft:oak_log", "minecraft:oak_planks")));
    }

    @Test
    void machineOutputsStayHiddenUntilTheMachineIsObtained()
    {
        RecipeIndex index = index();
        Set<ResourceLocation> hasIngredientsOnly = obtained("minecraft:oak_log", "minecraft:oak_planks",
                "create:brass_ingot");

        assertFalse(Unlocks.unlockedOutputs(STRICT, index, hasIngredientsOnly)
                .contains(key("item|create:brass_sheet")));

        Set<ResourceLocation> hasMixer = obtained("minecraft:oak_log", "minecraft:oak_planks",
                "create:brass_ingot", "create:mechanical_mixer");
        assertTrue(Unlocks.unlockedOutputs(STRICT, index, hasMixer).contains(key("item|create:brass_sheet")));
    }

    // Create re-lists ordinary shaped recipes under its own mechanical-crafter category, so the
    // same recipe object belongs to two categories.
    @Test
    void aRecipeListedByTwoCategoriesUnlocksThroughTheOpenOne()
    {
        Object shared = "planks";
        RecipeIndex index = RecipeIndex.of(
                Map.of(
                        CRAFTING, Map.of(shared, node(CRAFTING, List.of(items("minecraft:oak_log")),
                                key("item|minecraft:oak_planks"))),
                        AUTOMATIC, Map.of(shared, node(AUTOMATIC, List.of(items("minecraft:oak_log")),
                                key("item|minecraft:oak_planks")))),
                Map.of(AUTOMATIC, Set.of(rl("create:mechanical_crafter"))));

        assertEquals(Set.of(key("item|minecraft:oak_planks")),
                Unlocks.unlockedOutputs(STRICT, index, obtained("minecraft:oak_log")));
        assertTrue(Unlocks.recipeUnlocked(STRICT, index, index.node(CRAFTING, shared),
                obtained("minecraft:oak_log"), Set.of()));
        assertFalse(Unlocks.recipeUnlocked(STRICT, index, index.node(AUTOMATIC, shared),
                obtained("minecraft:oak_log"), Set.of()));
    }

    @Test
    void unlockingItemsAreTheOnesThatOpenSomething()
    {
        RecipeIndex index = index();

        // The log opens planks and the planks open sticks; brass is no use while the mixer that
        // consumes it is still locked away.
        assertEquals(obtained("minecraft:oak_log", "minecraft:oak_planks"),
                Unlocks.unlockingItems(STRICT, index, Set.of(), Set.of()));

        Set<ResourceLocation> hasLog = obtained("minecraft:oak_log");
        assertEquals(obtained("minecraft:oak_planks"),
                Unlocks.unlockingItems(STRICT, index, hasLog, Unlocks.unlockedOutputs(STRICT, index, hasLog)));
    }

    @Test
    void aCatalystIsMarkedWhenItIsTheMissingPiece()
    {
        RecipeIndex index = index();
        Set<ResourceLocation> hasBrass = obtained("create:brass_ingot");

        assertTrue(Unlocks.unlockingItems(STRICT, index, hasBrass,
                Unlocks.unlockedOutputs(STRICT, index, hasBrass)).contains(rl("create:mechanical_mixer")));
    }

    // What the marks are for: one plank satisfying the shared recipe clears the mark from all of
    // them, because none of the others opens anything the first has not already opened.
    @Test
    void obtainingOneAlternativeClearsTheMarkFromTheRest()
    {
        RecipeIndex index = RecipeIndex.of(
                Map.of(CRAFTING, Map.of("stick", node(CRAFTING,
                        List.of(items("minecraft:oak_planks", "minecraft:birch_planks")),
                        key("item|minecraft:stick")))),
                Map.of());

        assertEquals(obtained("minecraft:oak_planks", "minecraft:birch_planks"),
                Unlocks.unlockingItems(STRICT, index, Set.of(), Set.of()));

        Set<ResourceLocation> hasOak = obtained("minecraft:oak_planks");
        assertEquals(Set.of(),
                Unlocks.unlockingItems(STRICT, index, hasOak, Unlocks.unlockedOutputs(STRICT, index, hasOak)));
    }

    @Test
    void allInputs_marksOnlyTheFinalMissingInput()
    {
        RecipeIndex index = RecipeIndex.of(
                Map.of(CRAFTING, Map.of("torch", node(CRAFTING,
                        List.of(items("minecraft:stick"), items("minecraft:coal")), key("item|minecraft:torch")))),
                Map.of());

        assertEquals(Set.of(), Unlocks.unlockingItems(STRICT, index, Set.of(), Set.of()));
        assertEquals(obtained("minecraft:coal"),
                Unlocks.unlockingItems(STRICT, index, obtained("minecraft:stick"), Set.of()));
    }

    @Test
    void anAlreadyUnlockedOutputIsNotWorthMarking()
    {
        RecipeIndex index = RecipeIndex.of(
                Map.of(CRAFTING, Map.of(
                        "torch", node(CRAFTING, List.of(items("minecraft:coal")), key("item|minecraft:torch")),
                        "torch_alt", node(CRAFTING, List.of(items("minecraft:charcoal")), key("item|minecraft:torch")))),
                Map.of());

        Set<ResourceLocation> hasCoal = obtained("minecraft:coal");
        assertEquals(Set.of(),
                Unlocks.unlockingItems(STRICT, index, hasCoal, Unlocks.unlockedOutputs(STRICT, index, hasCoal)));
    }

    @Test
    void disabledRulesMarkNothing()
    {
        assertEquals(Set.of(), Unlocks.unlockingItems(ProgressionRules.OPEN, index(), Set.of(), Set.of()));
    }

    private static ResourceLocation rl(String id)
    {
        return ResourceLocation.parse(id);
    }

    private static Set<ResourceLocation> obtained(String... ids)
    {
        return Arrays.stream(ids).map(UnlocksTest::rl).collect(Collectors.toSet());
    }

    private static InputSlot items(String... ids)
    {
        return InputSlot.ofItems(obtained(ids));
    }

    @Test
    void discovered_needsTheRecipeUnlockedOrTheItemInHand()
    {
        ResourceLocation planks = rl("minecraft:oak_planks");

        assertFalse(Unlocks.discovered(Set.of(), Set.of(), planks));
        assertTrue(Unlocks.discovered(Set.of(key("item|minecraft:oak_planks")), Set.of(), planks));
        assertTrue(Unlocks.discovered(Set.of(), Set.of(planks), planks));
    }

    // A Bell and Create's creative-only blocks have no recipe at all, so nothing ever unlocks them;
    // picking one up is the only way they should be able to appear.
    @Test
    void discovered_hidesUncraftableThingsUntilObtained()
    {
        ResourceLocation bell = rl("minecraft:bell");

        assertFalse(Unlocks.discovered(Set.of(), Set.of(), bell));
        assertTrue(Unlocks.discovered(Set.of(), Set.of(bell), bell));
    }

    @Test
    void anItemOpeningOnlyAVariantOfAnOpenRecipeIsNotMarked()
    {
        RecipeIndex index = RecipeIndex.of(
                Map.of(CRAFTING, Map.of(
                        "oak", new RecipeNode(CRAFTING, List.of(items("minecraft:oak_boat"), items("minecraft:chest")),
                                Set.of(key("item|minecraft:oak_chest_boat")), "chest_boat", Set.of()),
                        "birch", new RecipeNode(CRAFTING, List.of(items("minecraft:birch_boat"), items("minecraft:chest")),
                                Set.of(key("item|minecraft:birch_chest_boat")), "chest_boat", Set.of()))),
                Map.of());

        Set<ResourceLocation> hasChest = obtained("minecraft:chest");
        assertEquals(obtained("minecraft:oak_boat", "minecraft:birch_boat"), Unlocks.unlockingItems(STRICT, index,
                hasChest, Unlocks.unlockedOutputs(STRICT, index, hasChest)));

        Set<ResourceLocation> hasOakBoat = obtained("minecraft:chest", "minecraft:oak_boat");
        assertEquals(Set.of(), Unlocks.unlockingItems(STRICT, index,
                hasOakBoat, Unlocks.unlockedOutputs(STRICT, index, hasOakBoat)));
    }

    @Test
    void outputsUsing_findsWhatAnInputMakes()
    {
        Set<ResourceLocation> hasLog = obtained("minecraft:oak_log");

        assertEquals(Set.of(key("item|minecraft:oak_planks")), Unlocks.outputsUsing(STRICT, index(),
                Set.of(key("item|minecraft:oak_log")), hasLog, Unlocks.unlockedOutputs(STRICT, index(), hasLog)));
    }

    // Brass sheets need the mixer, so searching brass must not reveal them before the player has one.
    @Test
    void outputsUsing_leavesOutLockedRecipes()
    {
        Set<UnlockKey> brass = Set.of(key("item|create:brass_ingot"));
        Set<ResourceLocation> hasBrass = obtained("create:brass_ingot");

        assertEquals(Set.of(), Unlocks.outputsUsing(STRICT, index(), brass, hasBrass, Set.of()));
        assertEquals(Set.of(key("item|create:brass_sheet")),
                Unlocks.outputsUsing(ProgressionRules.OPEN, index(), brass, Set.of(), Set.of()));
    }

    @Test
    void outputsUsing_matchesFluidInputs()
    {
        RecipeIndex index = RecipeIndex.of(
                Map.of(MIXING, Map.of("chocolate", node(MIXING,
                        List.of(fluidSlot("create:chocolate", "create:chocolate_bucket")),
                        key("item|create:bar_of_chocolate")))),
                Map.of());

        assertEquals(Set.of(key("item|create:bar_of_chocolate")), Unlocks.outputsUsing(ProgressionRules.OPEN,
                index, Set.of(key("fluid|create:chocolate")), Set.of(), Set.of()));
    }

    @Test
    void everyOutputIsMadeButNotEveryInput()
    {
        RecipeIndex index = index();

        assertTrue(index.lists(key("item|minecraft:stick")));
        assertFalse(index.lists(key("item|minecraft:oak_log")));
    }

    @Test
    void aRecipeWithItsOwnStationsNeedsEveryOne()
    {
        assertFalse(assembled(STRICT, "minecraft:stone_slab"));
        assertFalse(assembled(STRICT, "minecraft:stone_slab", "create:deployer"));
        assertFalse(assembled(STRICT, "create:deployer", "create:mechanical_press"));
        assertTrue(assembled(STRICT, "minecraft:stone_slab", "create:deployer", "create:mechanical_press"));
    }

    @Test
    void anyInputStillNeedsTheStations()
    {
        assertFalse(assembled(LOOSE, "minecraft:stone_slab"));
        assertFalse(assembled(LOOSE, "create:deployer", "create:mechanical_press"));
        assertTrue(assembled(LOOSE, "minecraft:stone_slab", "create:deployer", "create:mechanical_press"));
    }

    @Test
    void aPackThatDoesNotGateTheCategoryDoesNotGateItsStations()
    {
        assertTrue(assembled(new ProgressionRules(true, UnlockRule.ALL_INPUTS, false, Set.of()),
                "minecraft:stone_slab"));
        assertTrue(assembled(new ProgressionRules(true, UnlockRule.ALL_INPUTS, true, Set.of(ASSEMBLY)),
                "minecraft:stone_slab"));
    }

    @Test
    void theLastMissingStationIsMarked()
    {
        assertEquals(obtained("create:mechanical_press"), Unlocks.unlockingItems(STRICT, assembly(),
                obtained("minecraft:stone_slab", "create:deployer"), Set.of()));
    }

    private static boolean assembled(ProgressionRules rules, String... held)
    {
        return !Unlocks.unlockedOutputs(rules, assembly(), obtained(held)).isEmpty();
    }

    private static RecipeIndex assembly()
    {
        return RecipeIndex.of(Map.of(ASSEMBLY, Map.of("track", new RecipeNode(ASSEMBLY,
                List.of(items("minecraft:stone_slab")), Set.of(key("item|create:track")), "",
                obtained("create:deployer", "create:mechanical_press")))), Map.of());
    }

    // A mob's drops: nothing goes in, and there is no station to do it at.
    @Test
    void aPageShowsOnlyWhatThePlayerHasHeld()
    {
        RecipeIndex index = RecipeIndex.of(Map.of("jer:mob", Map.of("zombie", new RecipeNode("jer:mob", List.of(),
                Set.of(key("item|minecraft:rotten_flesh"), key("item|minecraft:iron_ingot"),
                        key("item|minecraft:potion|water"))))), Map.of());

        assertEquals(Set.of(), Unlocks.unlockedOutputs(STRICT, index, Set.of()));
        assertEquals(Set.of(key("item|minecraft:rotten_flesh"), key("item|minecraft:potion|water")),
                Unlocks.unlockedOutputs(STRICT, index, obtained("minecraft:rotten_flesh"),
                        Set.of(key("item|minecraft:potion|water"))));
    }

    // Just Enough Resources lists the mob's spawn egg as a catalyst of its drops.
    @Test
    void aCatalystNothingMakesLeavesAPageAPage()
    {
        RecipeNode drops = node("jer:mob", List.of(items("minecraft:zombie_spawn_egg").asCatalyst()),
                key("item|minecraft:rotten_flesh"));
        RecipeNode bud = node("ae2:growth", List.of(items("ae2:flawed_budding_quartz").asCatalyst()),
                key("item|ae2:small_quartz_bud"));
        RecipeNode budding = node(CRAFTING, List.of(items("minecraft:diamond")), key("item|ae2:flawed_budding_quartz"));
        RecipeIndex index = RecipeIndex.of(Map.of("jer:mob", Map.of(1, drops), "ae2:growth", Map.of(1, bud),
                CRAFTING, Map.of(1, budding)), Map.of());

        assertEquals(Set.of(key("item|minecraft:rotten_flesh")), index.describedKeys());
        assertEquals(Set.of(), Unlocks.unlockedOutputs(STRICT, index, Set.of()));
        assertEquals(Set.of(key("item|ae2:small_quartz_bud")),
                Unlocks.unlockedOutputs(STRICT, index, obtained("ae2:flawed_budding_quartz")));
    }

    // Lava on a page can still not be made, so asking for it must not become a gate.
    @Test
    void aPageDoesNotMakeItsFluids()
    {
        RecipeIndex index = RecipeIndex.of(Map.of(
                "jer:worldgen", Map.of(1, node("jer:worldgen", List.of(), key("fluid|minecraft:lava"))),
                CRAFTING, Map.of(1, node(CRAFTING, List.of(fluidSlot("minecraft:lava", "minecraft:lava_bucket"),
                        items("minecraft:stick")), key("item|minecraft:torch")))), Map.of());

        assertEquals(Set.of(key("item|minecraft:torch")),
                Unlocks.unlockedOutputs(STRICT, index, obtained("minecraft:stick")));
    }

    @Test
    void anEmptySlotDoesNotMakeAPageARecipe()
    {
        RecipeIndex index = RecipeIndex.of(Map.of("jer:mob", Map.of("zombie", node("jer:mob",
                List.of(InputSlot.ofItems(Set.of())), key("item|minecraft:rotten_flesh")))), Map.of());

        assertEquals(Set.of(), Unlocks.unlockedOutputs(STRICT, index, Set.of()));
    }

    @Test
    void whatAStationMakesFromNothingComesWithTheStation()
    {
        RecipeIndex index = RecipeIndex.of(
                Map.of(MIXING, Map.of("cobblestone", node(MIXING, List.of(), key("item|minecraft:cobblestone")))),
                Map.of(MIXING, Set.of(rl("create:mechanical_mixer"))));

        assertEquals(Set.of(), Unlocks.unlockedOutputs(STRICT, index, Set.of()));
        assertEquals(Set.of(key("item|minecraft:cobblestone")),
                Unlocks.unlockedOutputs(STRICT, index, obtained("create:mechanical_mixer")));
    }

    // An information page takes what it is about and shows no output. One page may cover several items.
    @Test
    void aNotedItemIsListedAndUnlocksOnceHeld()
    {
        InputSlot crops = items("farmersdelight:wild_rice", "farmersdelight:wild_onions");
        RecipeIndex index = RecipeIndex.of(
                Map.of("jei:information", Map.of("wild", new RecipeNode("jei:information", List.of(crops), Set.of()))),
                Map.of(), Set.of(key("item|farmersdelight:wild_rice"), key("item|farmersdelight:wild_onions")));

        assertTrue(index.lists(key("item|farmersdelight:wild_onions")));
        assertEquals(Set.of(), Unlocks.unlockedOutputs(STRICT, index, Set.of()));
        assertEquals(Set.of(key("item|farmersdelight:wild_rice")),
                Unlocks.unlockedOutputs(STRICT, index, obtained("farmersdelight:wild_rice")));
    }

    // JEI finds the rocket recipe by every rocket, but holding one does not open it without its ingredients.
    @Test
    void aNoteOnARecipeIsListedButNotUnlockedByHoldingIt()
    {
        RecipeIndex index = RecipeIndex.of(
                Map.of(CRAFTING, Map.of("rocket", node(CRAFTING, List.of(items("minecraft:gunpowder")),
                        key("item|minecraft:firework_rocket|1")))),
                Map.of(), Set.of(key("item|minecraft:firework_rocket|3")));

        assertTrue(index.lists(key("item|minecraft:firework_rocket|3")));
        assertEquals(Set.of(), Unlocks.unlockedOutputs(STRICT, index, Set.of(),
                Set.of(key("item|minecraft:firework_rocket|3"))));
    }

    @Test
    void onlyWhatACategoryIsDoneAtIsAStation()
    {
        assertTrue(index().isStation(rl("create:mechanical_mixer")));
        assertFalse(index().isStation(rl("minecraft:oak_planks")));
    }

    // Listed last to first, so every pass over the recipes opens only the next one.
    @Test
    void aChainUnlocksToItsEndInWhateverOrderItIsListed()
    {
        Map<Object, RecipeNode> chain = new LinkedHashMap<>();
        chain.put("dead end", node(CRAFTING, List.of(items("minecraft:diamond")), key("item|minecraft:diamond_block")));
        for (int step = 4; step > 0; step--)
            chain.put(step, node(CRAFTING, List.of(new InputSlot(Set.of(), Set.of(key("fluid|test:" + (step - 1))))),
                    key("fluid|test:" + step)));
        chain.put(0, node(CRAFTING, List.of(items("minecraft:sugar")), key("fluid|test:0")));
        RecipeIndex index = RecipeIndex.of(Map.of(CRAFTING, chain), Map.of());

        assertEquals(Set.of(), Unlocks.unlockedOutputs(STRICT, index, Set.of()));
        assertEquals(Set.of(key("fluid|test:0"), key("fluid|test:1"), key("fluid|test:2"), key("fluid|test:3"),
                key("fluid|test:4")), Unlocks.unlockedOutputs(STRICT, index, obtained("minecraft:sugar")));
    }

    private static InputSlot fluidSlot(String fluidId, String bucketId)
    {
        return new InputSlot(Set.of(rl(bucketId)), Set.of(UnlockKey.ofFluid(rl(fluidId), "")));
    }

    private static RecipeNode node(String category, List<InputSlot> inputs, UnlockKey output)
    {
        return new RecipeNode(category, inputs, Set.of(output));
    }

    private static RecipeIndex index()
    {
        return RecipeIndex.of(
                Map.of(
                        CRAFTING, Map.of(
                                "planks", node(CRAFTING, List.of(items("minecraft:oak_log")),
                                        key("item|minecraft:oak_planks")),
                                "stick", node(CRAFTING, List.of(items("minecraft:oak_planks")),
                                        key("item|minecraft:stick"))),
                        MIXING, Map.of(
                                "brass_sheet", node(MIXING, List.of(items("create:brass_ingot")),
                                        key("item|create:brass_sheet")))),
                Map.of(
                        CRAFTING, Set.of(rl("minecraft:crafting_table")),
                        MIXING, Set.of(rl("create:mechanical_mixer"))));
    }
}

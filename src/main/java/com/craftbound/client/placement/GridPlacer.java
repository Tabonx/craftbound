package com.craftbound.client.placement;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.craftbound.client.ServerSupport;
import com.craftbound.client.compat.Net;
import com.craftbound.client.jei.RecipeGroup;
import com.craftbound.obtained.PlayerItems;
import com.craftbound.placement.PlaceRecipePayload;
import com.craftbound.placement.PlacementAccess;
import com.craftbound.placement.RecipePlacement;
import com.craftbound.placement.Recipes;

import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

// Places a shown recipe into the open menu's input slots. The slots are server-owned, so the click
// only asks; CraftboundNetwork does the moving.
public final class GridPlacer implements RecipePlacer
{
    private final RecipeBookMenu menu;

    public GridPlacer(RecipeBookMenu menu)
    {
        this.menu = menu;
    }

    @Override
    public boolean offers(IRecipeLayoutDrawable<?> layout)
    {
        return placeable(layout).isPresent();
    }

    @Override
    public boolean canPlace(IRecipeLayoutDrawable<?> layout)
    {
        return placeable(layout).filter(recipe -> refusal(recipe).isEmpty()).isPresent();
    }

    @Override
    public void place(IRecipeLayoutDrawable<?> layout, boolean placeAll)
    {
        placeable(layout).ifPresent(recipe -> place(recipe, placeAll));
    }

    // The inputs the player cannot fill from what they have. Only asked of recipes the book can
    // place: elsewhere an input may be a tool the machine holds rather than one it consumes, and
    // JEI cannot tell the two apart.
    @Override
    public Set<IRecipeSlotView> missing(IRecipeLayoutDrawable<?> layout)
    {
        if (placeable(layout).flatMap(this::refusal).filter(PlaceRefusal.MISSING_ITEMS::equals).isEmpty())
            return Set.of();

        List<IRecipeSlotView> inputs = layout.getRecipeSlotsView().getSlotViews(RecipeIngredientRole.INPUT).stream()
                .filter(view -> view.getItemStacks().findAny().isPresent())
                .toList();
        List<MissingInputs.Slot<Item>> slots = inputs.stream()
                .map(view -> new MissingInputs.Slot<>(
                        view.getItemStacks().map(ItemStack::getItem).distinct().toList(),
                        view.getItemStacks().findFirst().map(ItemStack::getCount).orElse(1)))
                .toList();
        List<ItemStack> pool = PlayerItems.craftingPool(Minecraft.getInstance().player, menu).stream()
                .filter(GridPlacer::usable)
                .toList();
        return MissingInputs.of(slots, PlayerItems.counts(pool)).stream()
                .map(inputs::get)
                .collect(Collectors.toSet());
    }

    // Vanilla's placement passes over the others.
    private static boolean usable(ItemStack stack)
    {
        return !stack.isDamaged() && !stack.isEnchanted() && !stack.has(DataComponents.CUSTOM_NAME);
    }

    // The vanilla recipe behind a shown layout, if this menu can place it. The inventory also answers for
    // one too large for its grid, to say so. Gated on the layout's own category, so only the plain
    // crafting or furnace-family tab offers placement: Create shows ordinary crafting recipes under its
    // own "Automatic Shaped Crafting" tab as well, and there the recipe is meant for a mechanical
    // crafter, not for the grid.
    private Optional<RecipeHolder<?>> placeable(IRecipeLayoutDrawable<?> layout)
    {
        if (!isMenuCategory(layout.getRecipeCategory()))
            return Optional.empty();

        return layout.getRecipe() instanceof RecipeHolder<?> recipe
                && (menu instanceof InventoryMenu
                        ? RecipePlacement.takes(menu, recipe)
                        : RecipePlacement.canPlace(menu, recipe))
                ? Optional.of(recipe)
                : Optional.empty();
    }

    boolean isMadeUp(IRecipeLayoutDrawable<?> layout)
    {
        return isMenuCategory(layout.getRecipeCategory()) && layout.getRecipe() instanceof RecipeHolder<?> recipe
                && Recipes.isMadeUp(recipe, Minecraft.getInstance().level);
    }

    // The open menu's own category, so a furnace shows how copper is smelted rather than crafted
    // from nuggets. The first tab when the item has none there.
    @Override
    public int menuGroup(List<RecipeGroup> groups)
    {
        for (int i = 0; i < groups.size(); i++)
            if (isMenuCategory(groups.get(i).category()))
                return i;
        return 0;
    }

    private boolean isMenuCategory(IRecipeCategory<?> category)
    {
        return category.getRecipeType() == categoryFor(menu.getRecipeBookType());
    }

    // Typed as Object because it is only ever compared for identity, and JEI renamed the interface
    // it returns between the versions the book supports.
    private static Object categoryFor(RecipeBookType bookType)
    {
        return switch (bookType)
        {
            case CRAFTING -> RecipeTypes.CRAFTING;
            case FURNACE -> RecipeTypes.SMELTING;
            case BLAST_FURNACE -> RecipeTypes.BLASTING;
            case SMOKER -> RecipeTypes.SMOKING;
        };
    }

    @Override
    public List<Component> refusal(IRecipeLayoutDrawable<?> layout)
    {
        return placeable(layout).flatMap(this::refusal)
                .map(refusal -> List.<Component>of(Component.translatable("craftbound.recipebook.place"),
                        Component.translatable(refusal.key).withStyle(ChatFormatting.RED)))
                .orElse(List.of());
    }

    private Optional<PlaceRefusal> refusal(RecipeHolder<?> recipe)
    {
        LocalPlayer player = Minecraft.getInstance().player;
        return PlaceRefusal.of(RecipePlacement.canPlace(menu, recipe),
                PlacementAccess.of(player.getDoLimitedCrafting(), VanillaPlacement.knows(player, recipe)),
                ServerSupport.installed(), RecipePlacement.available(player, menu).canCraft(recipe.value(), null));
    }

    // A server without Craftbound cannot take our packet, so it is asked with vanilla's.
    private void place(RecipeHolder<?> recipe, boolean placeAll)
    {
        if (ServerSupport.installed())
        {
            Net.toServer(new PlaceRecipePayload(menu.containerId, Recipes.id(recipe), placeAll));
            return;
        }

        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null)
            VanillaPlacement.of(player, menu.containerId, recipe, placeAll).ifPresent(player.connection::send);
    }
}

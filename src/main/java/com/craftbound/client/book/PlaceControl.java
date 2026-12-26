package com.craftbound.client.book;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.craftbound.Craftbound;
import com.craftbound.client.compat.Canvas;
import com.craftbound.client.compat.Input;
import com.craftbound.client.integration.MenuBinding;
import com.craftbound.client.jei.BookIngredient;
import com.craftbound.client.jei.BookRecipes;
import com.craftbound.client.jei.RecipeGroup;
import com.craftbound.client.placement.RecipePlacer;
import com.craftbound.client.progression.Progression;

import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.recipe.RecipeIngredientRole;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

// The place button, drawn where the craftable filter sits while browsing. It shows only for recipes
// the open screen can take, and greys out and says why while placing would not work. What it shows is
// asked of the placer once a tick and whenever the shown recipe changes, never more than that.
final class PlaceControl
{
    private static final WidgetSprites CRAFTING = sprites("place_recipe");
    private static final WidgetSprites FURNACE = sprites("place_recipe_furnace");
    private static final Component PLACE = Component.translatable("craftbound.recipebook.place");
    private static final Component PLACE_ALL =
            Component.translatable("craftbound.recipebook.place.all").withStyle(ChatFormatting.GRAY);

    private Rect area = new Rect(0, 0, 0, 0);
    ImageButton button = button(CRAFTING);
    private RecipePlacer placer = null;
    private IRecipeLayoutDrawable<?> shown = null;
    private boolean stale = true;
    List<Component> tooltip = List.of();
    private Set<IRecipeSlotView> missing = Set.of();
    // The recipe whose greyed button was clicked, to mark what it is missing.
    private IRecipeLayoutDrawable<?> marked = null;

    private static WidgetSprites sprites(String name)
    {
        return new WidgetSprites(
                ResourceLocation.fromNamespaceAndPath(Craftbound.MODID, "recipe_book/" + name),
                ResourceLocation.fromNamespaceAndPath(Craftbound.MODID, "recipe_book/" + name + "_disabled"),
                ResourceLocation.fromNamespaceAndPath(Craftbound.MODID, "recipe_book/" + name + "_highlighted"));
    }

    private ImageButton button(WidgetSprites sprites)
    {
        ImageButton made = new ImageButton(area.x(), area.y(), BookGeometry.BUTTON_W, BookGeometry.BUTTON_H, sprites,
                b -> placer.place(shown, Input.shiftDown()), PLACE);
        made.visible = false;
        return made;
    }

    void bind(MenuBinding binding)
    {
        placer = binding.placer();
        button = button(binding.furnace() ? FURNACE : CRAFTING);
        tooltip = List.of();
        stale = true;
    }

    void layout(BookGeometry geometry)
    {
        area = geometry.place();
        button.setPosition(area.x(), area.y());
    }

    void tick()
    {
        stale = true;
    }

    // The recipe on show, or null while browsing.
    void show(IRecipeLayoutDrawable<?> recipe)
    {
        if (recipe == shown && !stale)
            return;
        shown = recipe;
        stale = false;
        button.visible = recipe != null && placer != null && placer.offers(recipe);
        if (!button.visible)
            return;
        button.active = placer.canPlace(recipe);
        missing = placer.missing(recipe);
        List<Component> lines = tooltip(placer.problem(recipe), button.active);
        if (!lines.equals(tooltip))
        {
            tooltip = lines;
            // The narrator says the button's name by itself.
            button.setTooltip(Tooltip.create(CommonComponents.joinLines(lines), CommonComponents.joinLines(
                    lines.stream().filter(line -> line != PLACE).toList())));
        }
    }

    private static List<Component> tooltip(List<Component> problem, boolean places)
    {
        List<Component> lines = new ArrayList<>(List.of(PLACE));
        lines.addAll(problem);
        if (places)
            lines.add(PLACE_ALL);
        return lines;
    }

    boolean shown()
    {
        return button.visible;
    }

    void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        if (button.visible)
            Canvas.widget(button, graphics, mouseX, mouseY, partialTick);
    }

    boolean click(double mouseX, double mouseY, int mouseButton)
    {
        if (!button.visible)
            return false;
        if (Input.click(button, mouseX, mouseY, mouseButton))
            return true;
        // An inactive button takes no clicks, so the greyed one is hit-tested here.
        if (button.active || !area.contains(mouseX, mouseY))
            return false;
        BookSounds.click();
        marked = shown;
        return true;
    }

    boolean marks(IRecipeLayoutDrawable<?> recipe)
    {
        return recipe == shown && button.visible
                && (recipe == marked || button.isHovered());
    }

    Set<IRecipeSlotView> missing(IRecipeLayoutDrawable<?> recipe)
    {
        return marks(recipe) ? missing : Set.of();
    }

    void showMissing(GuiGraphics graphics, IRecipeLayoutDrawable<?> recipe, int mouseX, int mouseY)
    {
        if (marks(recipe))
            placer.showMissing(graphics, recipe, mouseX, mouseY);
    }

    int menuGroup(List<RecipeGroup> groups)
    {
        return placer == null ? 0 : placer.menuGroup(groups);
    }

    // Places as many sets as the inventory allows, as shift on the button does.
    boolean quickPlace(BookIngredient ingredient)
    {
        if (placer == null)
            return false;
        Optional<IRecipeLayoutDrawable<?>> recipe = placer.firstPlaceable(
                BookRecipes.groupsFor(ingredient, RecipeIngredientRole.OUTPUT, Progression.gate()));
        recipe.ifPresent(found ->
        {
            BookSounds.click();
            placer.place(found, true);
        });
        return recipe.isPresent();
    }
}

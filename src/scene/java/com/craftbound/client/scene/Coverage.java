package com.craftbound.client.scene;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.craftbound.client.jei.JeiProbe;

import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.AbstractContainerMenu;

// Which of the screens that take recipes were toured, so one that a mod adds does not go unnoticed.
final class Coverage
{
    private final Set<Class<? extends AbstractContainerMenu>> known = new HashSet<>();
    private final Set<AbstractContainerMenu> toured = new HashSet<>();

    void tour()
    {
        known.addAll(JeiProbe.menusTakingRecipes());
        toured.add(Minecraft.getInstance().player.containerMenu);
    }

    List<String> missing()
    {
        return known.stream().filter(menu -> toured.stream().noneMatch(menu::isInstance))
                .map(Class::getSimpleName).sorted().toList();
    }
}

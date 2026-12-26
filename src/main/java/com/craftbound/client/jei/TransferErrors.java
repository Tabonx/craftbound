package com.craftbound.client.jei;

import java.lang.reflect.Array;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.contents.TranslatableContents;

// A transfer error hands its tooltip only to a JEI tooltip builder, whose methods change with
// nearly every JEI version. A proxy that keeps the text lines and ignores the rest fits them all.
final class TransferErrors
{
    // What a tooltip starts with to name JEI's own "+" button, in JEI and in AE2.
    private static final Set<String> TITLES = Set.of("jei.tooltip.transfer", "ae2.rei_jei_integration.move_items");

    static List<Component> tooltip(IRecipeTransferError error)
    {
        List<Component> lines = new ArrayList<>();
        ITooltipBuilder builder = (ITooltipBuilder) Proxy.newProxyInstance(ITooltipBuilder.class.getClassLoader(),
                new Class<?>[] {ITooltipBuilder.class}, (proxy, method, args) ->
                {
                    switch (method.getName())
                    {
                        case "equals" -> { return proxy == args[0]; }
                        case "hashCode" -> { return System.identityHashCode(proxy); }
                        case "toString" -> { return "transfer error tooltip"; }
                        case "add" -> add(lines, args[0]);
                        case "addAll" -> ((Collection<?>) args[0]).forEach(line -> add(lines, line));
                        default -> { }
                    }
                    return emptyValue(method.getReturnType(), proxy);
                });
        error.getTooltip(builder);
        lines.removeIf(TransferErrors::isTitle);
        return lines;
    }

    private static boolean isTitle(Component line)
    {
        return line.getContents() instanceof TranslatableContents text && TITLES.contains(text.getKey());
    }

    // Whatever a builder method returns, without a null to unbox or to call the next method on.
    private static Object emptyValue(Class<?> type, Object builder)
    {
        if (type == List.class)
            return List.of();
        if (type.isInstance(builder))
            return builder;
        return type.isPrimitive() && type != void.class ? Array.get(Array.newInstance(type, 1), 0) : null;
    }

    private static void add(List<Component> lines, Object line)
    {
        if (line instanceof Component component)
            lines.add(component);
        else if (line instanceof FormattedText text)
            lines.add(Component.literal(text.getString()));
    }

    private TransferErrors() {}
}

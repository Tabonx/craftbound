package com.craftbound.client.scene;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.lwjgl.glfw.GLFW;

import com.craftbound.client.book.BookSession;
import com.craftbound.client.jei.JeiSession;
import com.craftbound.client.jei.RecipeIndexBuilder;
import com.craftbound.client.screen.Screens;
import com.craftbound.platform.CraftboundConfig;
import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.commands.CommandSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.common.ModConfigSpec;

// Everything a scene asks of the game itself. All of it runs on the client's own thread.
final class Stage
{
    private static final Minecraft GAME = Minecraft.getInstance();
    private static final double REACH = 3;

    static boolean modPresent(String mod)
    {
        return BuiltInRegistries.ITEM.keySet().stream().anyMatch(item -> item.getNamespace().equals(mod));
    }

    static boolean atTitle()
    {
        return GAME.getOverlay() == null && Screens.current() instanceof TitleScreen;
    }

    // The demo's settings are the one plain survival set every version still offers ready made.
    static void enterWorld(String name)
    {
        GAME.createWorldOpenFlows().createFreshLevel(name, MinecraftServer.DEMO_SETTINGS,
                new WorldOptions(0, false, false), Stage::flat, Screens.current());
    }

    //? if >=1.21.4 {
    /*private static WorldDimensions flat(HolderLookup.Provider registries)
    {
        return WorldPresets.createFlatWorldDimensions(registries);
    }
    *///?} else {
    private static WorldDimensions flat(RegistryAccess registries)
    {
        return registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value()
                .createWorldDimensions();
    }
    //?}

    static boolean inWorld()
    {
        return GAME.level != null && GAME.player != null && GAME.getOverlay() == null && Screens.current() == null
                && GAME.player.onGround() && JeiSession.running() && RecipeIndexBuilder.current().isPresent();
    }

    static void leaveWorld()
    {
        if (BookSession.get().isOpen())
            BookSession.get().toggleOpen();
        if (BookSession.get().isFiltering())
            BookSession.get().toggleFiltering();
        GAME.getConnection().getConnection().disconnect(Component.literal("The scene is over"));
        GAME.disconnect(new TitleScreen(), false);
    }

    static int ticks()
    {
        return GAME.player == null ? 0 : GAME.player.tickCount;
    }

    // A command that does nothing counts as failed, the way a command block sees it.
    static CompletableFuture<Void> command(String command)
    {
        MinecraftServer server = GAME.getSingleplayerServer();
        return CompletableFuture.runAsync(() ->
        {
            List<String> said = new ArrayList<>();
            boolean[] succeeded = {false};
            var source = server.createCommandSourceStack().withSource(new Listener(said))
                    .withCallback((success, result) -> succeeded[0] |= success);
            server.getCommands().performPrefixedCommand(source, "execute as @p at @s run " + command);
            if (!succeeded[0])
                throw new SceneFailure("command failed: " + String.join(" ", said));
        }, server);
    }

    // The config belongs to the world, so it ends with the scene.
    static void config(String key, String value)
    {
        ModConfigSpec.ConfigValue<Object> setting = CraftboundConfig.SPEC.getValues().get(key);
        if (setting == null)
            throw new SceneFailure("there is no config " + key);
        setting.set(setting.get() instanceof Enum<?> now
                ? Enum.valueOf(now.getDeclaringClass(), value)
                : Boolean.valueOf(value));
    }

    // Hits the side the player would see, as a block can hold several things to click.
    static void use(BlockPos block)
    {
        Vec3 eyes = GAME.player.getEyePosition();
        Vec3 middle = Vec3.atCenterOf(block);
        BlockHitResult seen = GAME.level.clip(new ClipContext(eyes, middle, ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, GAME.player));
        GAME.gameMode.useItemOn(GAME.player, InteractionHand.MAIN_HAND, seen.getBlockPos().equals(block)
                ? seen
                : new BlockHitResult(middle, Direction.UP, block, false));
    }

    static void use(String entityType)
    {
        Entity target = GAME.level.getEntities(GAME.player, GAME.player.getBoundingBox().inflate(REACH)).stream()
                .filter(entity -> EntityType.getKey(entity.getType()).toString().equals(entityType))
                .min(Comparator.comparingDouble(GAME.player::distanceToSqr))
                .orElseThrow(() -> new SceneFailure("no " + entityType + " is in reach"));
        var hit = new EntityHitResult(target);
        //? if >=26.1 {
        /*GAME.gameMode.interact(GAME.player, target, hit, InteractionHand.MAIN_HAND);
        *///?} else {
        if (!GAME.gameMode.interactAt(GAME.player, target, hit, InteractionHand.MAIN_HAND).consumesAction())
            GAME.gameMode.interact(GAME.player, target, InteractionHand.MAIN_HAND);
        //?}
    }

    static void resize(int width, int height)
    {
        GLFW.glfwSetWindowSize(Input.window(), width, height);
    }

    static boolean resized(int width, int height)
    {
        return GAME.getWindow().getWidth() == width && GAME.getWindow().getHeight() == height;
    }

    static void scale(int scale)
    {
        GAME.options.guiScale().set(scale);
        GAME.resizeDisplay();
    }

    static int scale()
    {
        return (int) GAME.getWindow().getGuiScale();
    }

    static void clearMessages()
    {
        GAME.getToasts().clear();
        GAME.gui.getChat().clearMessages(true);
    }

    static CompletableFuture<Void> screenshot(Path file)
    {
        var saved = new CompletableFuture<Void>();
        //? if >=1.21.5 {
        /*Screenshot.takeScreenshot(GAME.getMainRenderTarget(), image -> save(image, file, saved));
        *///?} else {
        save(Screenshot.takeScreenshot(GAME.getMainRenderTarget()), file, saved);
        //?}
        return saved;
    }

    private static void save(NativeImage image, Path file, CompletableFuture<Void> saved)
    {
        try (image)
        {
            image.writeToFile(file);
            saved.complete(null);
        }
        catch (Exception e)
        {
            saved.completeExceptionally(e);
        }
    }

    private record Listener(List<String> said) implements CommandSource
    {
        @Override
        public void sendSystemMessage(Component message)
        {
            said.add(message.getString());
        }

        @Override
        public boolean acceptsSuccess()
        {
            return true;
        }

        @Override
        public boolean acceptsFailure()
        {
            return true;
        }

        @Override
        public boolean shouldInformAdmins()
        {
            return false;
        }
    }

    private Stage() {}
}

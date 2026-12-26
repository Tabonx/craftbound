package com.craftbound.client.scene;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.apache.maven.artifact.versioning.InvalidVersionSpecificationException;
import org.apache.maven.artifact.versioning.VersionRange;
import org.lwjgl.glfw.GLFW;

import com.craftbound.client.jei.JeiSession;
import com.craftbound.client.jei.RecipeIndexBuilder;
import com.craftbound.client.screen.Screens;
import com.craftbound.platform.CraftboundConfig;
import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.commands.CommandSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.gui.ModMismatchDisconnectedScreen;
import net.neoforged.neoforge.common.ModConfigSpec;

// Everything a scene asks of the game itself. All of it runs on the client's own thread.
final class Stage
{
    private static final Minecraft GAME = Minecraft.getInstance();
    private static final double REACH = 3;

    static final int UNLIMITED_FRAMES = 260;
    static final String ANY_VERSION = "[0,)";

    // The versions are a Maven range.
    static boolean modPresent(String mod, String versions)
    {
        try
        {
            VersionRange range = VersionRange.createFromVersionSpec(versions);
            return ModList.get().getModContainerById(mod)
                    .filter(container -> range.containsVersion(container.getModInfo().getVersion())).isPresent();
        }
        catch (InvalidVersionSpecificationException e)
        {
            throw new SceneFailure("'" + versions + "' is not a version range");
        }
    }

    static boolean atTitle()
    {
        return GAME.getOverlay() == null && Screens.current() instanceof TitleScreen;
    }

    // The demo's settings are the one plain survival set every version still offers ready made.
    // Peaceful from the start, or a slime is there before the first command.
    static void enterWorld(String name)
    {
        LevelSettings settings = MinecraftServer.DEMO_SETTINGS.withDifficulty(Difficulty.PEACEFUL);
        // These versions copy settings without copying their game rules, so a rule would outlive its world.
        //? if >=1.21.4 <1.21.8 {
        /*settings = new LevelSettings(settings.levelName(), settings.gameType(), settings.hardcore(),
                settings.difficulty(), settings.allowCommands(), new GameRules(FeatureFlags.DEFAULT_FLAGS),
                settings.getDataConfiguration());
        *///?}
        GAME.createWorldOpenFlows().createFreshLevel(name, settings,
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

    // The client keeps what it knows of a server by how the server list names it, which need not be where
    // it really is. So every world gets an entry of its own, and a LAN world another address each time.
    static void joinServer(String world, String address, boolean lan)
    {
        ServerData listed = lan
                ? new ServerData("Host - " + world, world + ":" + System.nanoTime(), ServerData.Type.LAN)
                : new ServerData(world, world, ServerData.Type.OTHER);
        ConnectScreen.startConnecting(Screens.current(), GAME, ServerAddress.parseString(address), listed, false, null);
    }

    static boolean inWorld()
    {
        Screen screen = Screens.current();
        if (screen instanceof DisconnectedScreen || screen instanceof ModMismatchDisconnectedScreen)
            throw new SceneFailure("the server refused: " + screen.getNarrationMessage().getString());
        return GAME.level != null && GAME.player != null && GAME.getOverlay() == null && Screens.current() == null
                && GAME.player.onGround() && JeiSession.running() && RecipeIndexBuilder.current().isPresent();
    }

    static boolean alive()
    {
        return GAME.player != null && GAME.player.isAlive() && Screens.current() == null;
    }

    static void leaveWorld()
    {
        if (GAME.getConnection() != null)
            GAME.getConnection().getConnection().disconnect(Component.literal("The scene is over"));
        GAME.disconnect(new TitleScreen(), false);
    }

    static void reenterWorld(String name)
    {
        GAME.createWorldOpenFlows().openWorld(name, () -> {});
    }

    static int serverTicks()
    {
        return GAME.getSingleplayerServer().getTickCount();
    }

    // Run as the player with the server's rights. A command that does nothing counts as failed, the way
    // a command block sees it.
    static CompletableFuture<Void> command(String command)
    {
        MinecraftServer server = GAME.getSingleplayerServer();
        return CompletableFuture.runAsync(() ->
        {
            List<String> said = new ArrayList<>();
            boolean[] succeeded = {false};
            var player = server.getPlayerList().getPlayers().get(0);
            var source = server.createCommandSourceStack().withEntity(player).withPosition(player.position())
                    .withRotation(player.getRotationVector()).withSource(new Listener(said))
                    .withCallback((success, result) -> succeeded[0] |= success);
            server.getCommands().performPrefixedCommand(source, command);
            if (!succeeded[0])
                throw new SceneFailure("command failed: " + String.join(" ", said));
        }, server);
    }

    // Scenes name a rule the way it was called before 1.21.11.
    static String gameRule(String name, String value)
    {
        //? if >=1.21.11 {
        /*String now = switch (name)
        {
            case "doMobSpawning" -> "spawn_mobs";
            case "doLimitedCrafting" -> "limited_crafting";
            case "keepInventory" -> "keep_inventory";
            default -> throw new SceneFailure("add the new name of the game rule " + name + " to Stage.gameRule");
        };
        *///?} else {
        String now = name;
        //?}
        return "gamerule " + now + " " + value;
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

    static void frameRate(int frames)
    {
        GAME.options.framerateLimit().set(frames);
    }

    static void clearMessages()
    {
        GAME.getToasts().clear();
        GAME.gui.getChat().clearMessages(true);
    }

    static boolean drawn()
    {
        return GAME.level == null || GAME.levelRenderer.hasRenderedAllSections();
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

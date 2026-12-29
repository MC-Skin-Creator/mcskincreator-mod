/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod;

import java.nio.file.Path;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

//? if fabric {
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
//?} elif quilt {
/*import org.quiltmc.loader.api.QuiltLoader;
*///?} elif neoforge {
/*import net.neoforged.fml.ModList;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
*///?} else {
/*import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
*///?}
//? if forge && <1.20.5 {
/*import net.minecraftforge.client.event.RenderGuiEvent;
*///?}
//? if fabric && >=26.1 {
/*import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
*///?} elif fabric {
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
//?} elif forge && <1.21.6 {
/*import net.minecraftforge.common.MinecraftForge;
*///?}
import net.minecraft.client.KeyMapping;

/**
 * What the mod asks of the loader it runs on, outside of hooking into the game.
 *
 * <p>Fabric, Quilt, NeoForge and Forge answer the same questions under different names, so
 * the answers are read here and nowhere else: the rest of the mod never names a
 * loader. The menu entry and the entry point are the only other loader-facing code,
 * because they are where each loader hands the mod control.
 */
public final class Platform {
    private Platform() {
    }

    /** The game's config folder, where the mod keeps the project and the saved skins. */
    public static Path configDir() {
        //? if fabric {
        return FabricLoader.getInstance().getConfigDir();
        //?} elif quilt {
        /*return QuiltLoader.getConfigDir();
        *///?} else {
        /*return FMLPaths.CONFIGDIR.get();
        *///?}
    }

    /** The game's own folder, the one holding {@code mods/} and {@code config/}. */
    public static Path gameDir() {
        //? if fabric {
        return FabricLoader.getInstance().getGameDir();
        //?} elif quilt {
        /*return QuiltLoader.getGameDir();
        *///?} else {
        /*return FMLPaths.GAMEDIR.get();
        *///?}
    }

    /**
     * The root of the mod's own files, on the one loader that does not hand them to the
     * game itself. Quilt Loader registers no mod resources - QSL or the Fabric API did -
     * so on Quilt the mod adds its translations and textures as a pack of its own, see
     * {@code mixin/ResourceManagerMixin}. The other loaders do it already: empty there.
     */
    public static Optional<Path> unregisteredResources() {
        //? if quilt {
        /*return QuiltLoader.getModContainer(MCSkinCreatorClient.MOD_ID).map(container -> container.rootPath());
        *///?} else {
        return Optional.empty();
        //?}
    }

    /**
     * Runs {@code action} at the end of every tick of the client, in a world or not, paused or
     * not. On Quilt, which has no event for it, {@code mixin/MinecraftMixin} calls the studio.
     */
    public static void onClientTick(Runnable action) {
        //? if fabric {
        ClientTickEvents.END_CLIENT_TICK.register(client -> action.run());
        //?} elif neoforge {
        /*NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> action.run());
        *///?} elif forge && >=1.21.6 {
        /*TickEvent.ClientTickEvent.Post.BUS.addListener(event -> action.run());
        *///?} elif forge {
        /*MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                action.run();
            }
        });
        *///?}
    }

    /**
     * Adds a key to the game's controls. Called from the entry point; the key itself is only
     * asked for when the loader is ready for it. On Quilt it is {@code mixin/OptionsMixin}.
     */
    public static void registerKey(Supplier<KeyMapping> key) {
        //? if fabric && >=26.1 {
        /*KeyMappingHelper.registerKeyMapping(key.get());
        *///?} elif fabric {
        KeyBindingHelper.registerKeyBinding(key.get());
        //?} elif neoforge {
        /*ModLoadingContext.get().getActiveContainer().getEventBus()
                .addListener((RegisterKeyMappingsEvent event) -> event.register(key.get()));
        *///?} elif forge && >=1.21.9 {
        /*RegisterKeyMappingsEvent.BUS.addListener(event -> event.register(key.get()));
        *///?} elif forge && >=1.21.6 {
        /*RegisterKeyMappingsEvent.getBus(FMLJavaModLoadingContext.get().getModBusGroup())
                .addListener(event -> event.register(key.get()));
        *///?} elif forge {
        /*FMLJavaModLoadingContext.get().getModEventBus()
                .addListener((RegisterKeyMappingsEvent event) -> event.register(key.get()));
        *///?}
    }

    /**
     * Leaves the game's HUD undrawn while {@code hidden}. For Forge up to 1.20.4 alone, which
     * draws the HUD with a class of its own that {@code mixin/GuiMixin} never sees.
     */
    public static void leaveOutHud(BooleanSupplier hidden) {
        //? if forge && <1.20.5 {
        /*MinecraftForge.EVENT_BUS.addListener((RenderGuiEvent.Pre event) -> {
            if (hidden.getAsBoolean()) {
                event.setCanceled(true);
            }
        });
        *///?}
    }

    /** The mod version as the loader read it from the mod's metadata file. */
    public static String modVersion() {
        //? if fabric {
        return FabricLoader.getInstance()
                .getModContainer(MCSkinCreatorClient.MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
        //?} elif quilt {
        /*// Quilt throws rather than answer outside a running game - in the tests.
        try {
            return QuiltLoader.getModContainer(MCSkinCreatorClient.MOD_ID)
                    .map(container -> container.metadata().version().raw())
                    .orElse("unknown");
        } catch (RuntimeException notLoaded) {
            return "unknown";
        }
        *///?} elif neoforge || <26.1 {
        /*// Null outside a running game - in the tests - where Fabric still answers.
        ModList mods = ModList.get();
        if (mods == null) {
            return "unknown";
        }
        return mods.getModContainerById(MCSkinCreatorClient.MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("unknown");
        *///?} else {
        /*// Forge from 26.1: the same question, asked of a ModList made static. Outside a
        // running game - in the tests - its static initialiser fails instead of
        // answering null, and every later call fails to load the class: both are
        // LinkageErrors, and neither can happen once the game has loaded the mod.
        try {
            return ModList.getModContainerById(MCSkinCreatorClient.MOD_ID)
                    .map(container -> container.getModInfo().getVersion().toString())
                    .orElse("unknown");
        } catch (LinkageError notLoaded) {
            return "unknown";
        }
        *///?}
    }
}

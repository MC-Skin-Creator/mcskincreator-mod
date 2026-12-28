/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod;

import fr.clixmods.mcsc.mod.ui.MenuButtons;
//? if fabric || quilt {
import net.fabricmc.api.ClientModInitializer;
//?}
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;

/**
 * Client entry point of the mod: the editor, and all that a player sees.
 *
 * <p>Never loaded by a dedicated server, which only knows {@link MCSkinCreator}.
 *
 * <p>Fabric finds it through {@code fabric.mod.json} and calls
 * {@code onInitializeClient}; Quilt does the same through {@code quilt.mod.json} - the
 * {@code client} entrypoint and its interface are Quilt Loader's own, shipped inside it
 * since QSL stopped following game versions. On NeoForge and Forge it is
 * {@link MCSkinCreator} that calls {@link #start}, on a client only. All four end there.
 */
//? if fabric || quilt {
public final class MCSkinCreatorClient implements ClientModInitializer {
//?} else {
/*public final class MCSkinCreatorClient {
*///?}
    public static final String MOD_ID = MCSkinCreator.MOD_ID;

    public static final Logger LOGGER = MCSkinCreator.LOGGER;

    //? if fabric || quilt {
    @Override
    public void onInitializeClient() {
        start();
    }
    //?}

    static void start() {
        // Printed on every launch so a player can tell at a glance, from the log
        // alone, whether the mod is actually loaded and which build they run.
        LOGGER.info("MC Skin Creator {} loaded", version());
        MenuButtons.register();
    }

    /**
     * One of the mod's own resource locations.
     *
     * <p>The factory has had two spellings: {@code fromNamespaceAndPath} from 1.21, the
     * public constructor before it.
     */
    public static Identifier id(String path) {
        //? if >=1.21 {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
        //?} else {
        /*return new Identifier(MOD_ID, path);
        *///?}
    }

    /** The mod version as declared in the loader's metadata file. */
    public static String version() {
        return Platform.modVersion();
    }
}

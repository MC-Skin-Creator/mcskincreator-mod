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
import fr.clixmods.mcsc.mod.sharing.ClientSharingNetwork;
import net.fabricmc.api.ClientModInitializer;
//?} elif neoforge {
/*import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
*///?}
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;

/**
 * Client entry point of the mod, which is nearly all of it: the editor. What a server runs
 * is {@link MCSkinCreator}, and it never loads this class.
 *
 * <p>Fabric finds it through {@code fabric.mod.json} and calls
 * {@code onInitializeClient}; Quilt does the same through {@code quilt.mod.json} - the
 * {@code client} entrypoint and its interface are Quilt Loader's own, shipped inside it
 * since QSL stopped following game versions. NeoForge finds it by its annotation and
 * calls the constructor, on the client only. Forge has one entry point for both sides, which
 * calls {@code start} itself. All four end there.
 */
//? if fabric || quilt {
public final class MCSkinCreatorClient implements ClientModInitializer {
//?} elif neoforge {
/*@Mod(value = MCSkinCreatorClient.MOD_ID, dist = Dist.CLIENT)
public final class MCSkinCreatorClient {
*///?} else {
/*public final class MCSkinCreatorClient {
*///?}
    public static final String MOD_ID = MCSkinCreator.MOD_ID;

    public static final Logger LOGGER = MCSkinCreator.LOGGER;

    //? if fabric || quilt {
    @Override
    public void onInitializeClient() {
        ClientSharingNetwork.register();
        start();
    }
    //?} elif neoforge {
    /*public MCSkinCreatorClient() {
        start();
    }
    *///?} else {
    /*private MCSkinCreatorClient() {
    }
    *///?}

    static void start() {
        // Printed on every launch so a player can tell at a glance, from the log
        // alone, whether the mod is actually loaded and which build they run.
        LOGGER.info("MC Skin Creator {} loaded", version());
        MenuButtons.register();
    }

    /** One of the mod's own resource locations: see {@link MCSkinCreator#id}. */
    public static Identifier id(String path) {
        return MCSkinCreator.id(path);
    }

    /** The mod version as declared in the loader's metadata file. */
    public static String version() {
        return Platform.modVersion();
    }
}

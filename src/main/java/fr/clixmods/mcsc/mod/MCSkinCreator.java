/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod;

import fr.clixmods.mcsc.mod.sharing.SharingNetwork;
//? if fabric || quilt {
import net.fabricmc.api.ModInitializer;
//?} elif neoforge {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
*///?} elif >=1.21.6 {
/*import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
*///?} else {
/*import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
*///?}
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The entry point common to a client and a dedicated server, where the mod does one thing:
 * it lets the players who have it see what the others wear on top of their skin. See the
 * {@code sharing} package.
 *
 * <p>Everything this class reaches on a server has to do without the game's client classes,
 * which are not there: {@code DedicatedServerTest} loads it all without them. The editor
 * starts from {@link MCSkinCreatorClient}. Forge has one entry point per mod, so there this
 * one starts the other, on a client alone.
 */
//? if fabric || quilt {
public final class MCSkinCreator implements ModInitializer {
//?} else {
/*@Mod(MCSkinCreator.MOD_ID)
public final class MCSkinCreator {
*///?}
    public static final String MOD_ID = "mcskincreator";

    public static final Logger LOGGER = LoggerFactory.getLogger("MC Skin Creator");

    //? if fabric || quilt {
    @Override
    public void onInitialize() {
        SharingNetwork.register();
    }
    //?} elif neoforge {
    /*public MCSkinCreator(IEventBus bus) {
        SharingNetwork.register(bus);
    }
    *///?} elif >=1.21.6 {
    /*// The context is unused, but it is the constructor Forge documents and looks for.
    public MCSkinCreator(FMLJavaModLoadingContext context) {
        start();
    }
    *///?} else {
    /*// Forge before EventBus 7 constructs the mod with no argument at all.
    public MCSkinCreator() {
        start();
    }
    *///?}

    //? if forge {
    /*private static void start() {
        SharingNetwork.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            MCSkinCreatorClient.start();
        }
    }
    *///?}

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
}

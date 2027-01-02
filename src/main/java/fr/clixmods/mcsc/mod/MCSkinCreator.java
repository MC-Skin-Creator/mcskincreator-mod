/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod;

import fr.clixmods.mcsc.mod.server.SkinRefresh;
//? if fabric {
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
//?} elif quilt {
/*import net.fabricmc.api.ModInitializer;
*///?} elif neoforge {
/*import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
*///?} elif >=1.21.6 {
/*import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
*///?} else {
/*import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
*///?}
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The entry point of what runs on both sides, a dedicated server included: the command
 * through which a player has everyone shown their new skin, see {@link SkinRefresh}.
 *
 * <p>A server loads this class, and what it names is all it loads: nothing here, in
 * {@code server/} or in the mixins outside the {@code client} list may reach a class of the
 * game's client. The editor starts from {@link MCSkinCreatorClient}, which Fabric and Quilt
 * call themselves on a client, and which NeoForge and Forge, whose mods have one entry
 * point, are handed from here.
 *
 * <p>Quilt has no event for "the commands are being registered" without QSL:
 * {@link fr.clixmods.mcsc.mod.mixin.CommandsMixin} stands in for it.
 */
//? if fabric || quilt {
public final class MCSkinCreator implements ModInitializer {
//?} else {
/*@Mod(MCSkinCreator.MOD_ID)
public final class MCSkinCreator {
*///?}
    public static final String MOD_ID = "mcskincreator";

    public static final Logger LOGGER = LoggerFactory.getLogger("MC Skin Creator");

    //? if fabric {
    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, context, side) -> SkinRefresh.register(dispatcher));
    }
    //?} elif quilt {
    /*@Override
    public void onInitialize() {
        // Nothing to register: the mixin adds the command.
    }
    *///?} elif neoforge {
    /*public MCSkinCreator(Dist side) {
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> SkinRefresh.register(event.getDispatcher()));
        if (side.isClient()) {
            MCSkinCreatorClient.start();
        }
    }
    *///?} elif >=1.21.6 {
    /*// The context is unused, but it is the constructor Forge documents and looks for.
    public MCSkinCreator(FMLJavaModLoadingContext context) {
        RegisterCommandsEvent.BUS.addListener(event -> SkinRefresh.register(event.getDispatcher()));
        if (FMLEnvironment.dist.isClient()) {
            MCSkinCreatorClient.start();
        }
    }
    *///?} else {
    /*// Forge before EventBus 7 constructs the mod with no argument at all.
    public MCSkinCreator() {
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> SkinRefresh.register(event.getDispatcher()));
        if (FMLEnvironment.dist.isClient()) {
            MCSkinCreatorClient.start();
        }
    }
    *///?}
}

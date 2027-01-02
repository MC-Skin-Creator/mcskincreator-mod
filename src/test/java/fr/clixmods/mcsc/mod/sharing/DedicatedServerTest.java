/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.InputStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * What a dedicated server loads of the mod, loaded where the client does not exist. A class
 * is checked by the JVM and initialised, and its fields and methods named, which is when one
 * that leans on the client brings a server down.
 */
class DedicatedServerTest {
    private static final String MOD = "fr.clixmods.mcsc.mod.";

    /** Reads the mod's classes itself, so that what they name is asked of it. */
    private static final class WithoutClient extends ClassLoader {
        WithoutClient() {
            super(DedicatedServerTest.class.getClassLoader());
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (name.startsWith("net.minecraft.client.") || name.startsWith("com.mojang.blaze3d.")
                    || name.startsWith("net.fabricmc.fabric.api.client.") || name.startsWith(MOD + "ui.")
                    || name.startsWith(MOD + "MCSkinCreatorClient") || name.startsWith(MOD + "sharing.Client")) {
                throw new ClassNotFoundException(name + " is not on a server");
            }
            if (!name.startsWith(MOD)) {
                return super.loadClass(name, resolve);
            }
            synchronized (getClassLoadingLock(name)) {
                Class<?> known = findLoadedClass(name);
                if (known != null) {
                    return known;
                }
                try (InputStream file = getResourceAsStream(name.replace('.', '/') + ".class")) {
                    if (file == null) {
                        throw new ClassNotFoundException(name);
                    }
                    byte[] code = file.readAllBytes();
                    return defineClass(name, code, 0, code.length);
                } catch (IOException cause) {
                    throw new ClassNotFoundException(name, cause);
                }
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"MCSkinCreator", "sharing.SharingNetwork", "sharing.ServerSharing",
            "sharing.SharingRoom", "sharing.SharingMessages", "sharing.SharedJson", "sharing.SharedLook",
            "sharing.LookFields", "accessory.WornAccessory", "accessory.Accessories", "catalog.Rgb"})
    void loadsWithoutTheClient(String name) throws ClassNotFoundException {
        load(name);
    }

    @Test
    @DisplayName("the payload too, on the targets that have one")
    void loadsThePayload() throws ClassNotFoundException {
        if (getClass().getResource("SharingPayload.class") != null) {
            load("sharing.SharingPayload");
        }
    }

    @Test
    @DisplayName("and the loader above does catch a class that needs the client")
    void catches() {
        assertThrows(NoClassDefFoundError.class, () -> load("accessory.AccessoryModels"));
    }

    private static void load(String name) throws ClassNotFoundException {
        WithoutClient loader = new WithoutClient();
        Class<?> loaded = Class.forName(MOD + name, true, loader);
        assertSame(loader, loaded.getClassLoader());
        loaded.getDeclaredMethods();
        loaded.getDeclaredFields();
        loaded.getDeclaredConstructors();
    }
}

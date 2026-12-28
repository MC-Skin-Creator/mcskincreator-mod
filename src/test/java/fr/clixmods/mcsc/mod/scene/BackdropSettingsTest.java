/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The backdrop comes back after a restart, and a damaged file costs the choice alone. */
class BackdropSettingsTest {
    @TempDir
    Path folder;
    private Path file;

    @BeforeEach
    void inAFolderThatDoesNotExistYet() {
        this.file = this.folder.resolve("mcskincreator").resolve(BackdropSettings.FILE_NAME);
    }

    @Test
    void theChoiceIsReadBack() {
        BackdropSettings settings = BackdropSettings.at(this.file);
        settings.setBackdrop(SceneBackdrop.CHERRY_TREES);
        settings.setColor(0x0A7F33);
        settings.save();

        BackdropSettings reread = BackdropSettings.at(this.file);
        assertSame(SceneBackdrop.CHERRY_TREES, reread.backdrop());
        assertEquals(0x0A7F33, reread.color());
    }

    @Test
    void withNoFileItIsTheScenesOwnDark() {
        assertDefaults(BackdropSettings.at(this.file));
    }

    @Test
    void nothingIsWrittenUntilSomethingChanges() {
        BackdropSettings settings = BackdropSettings.at(this.file);
        settings.setBackdrop(SceneBackdrop.PANEL);
        settings.setColor(BackdropSettings.DEFAULT_COLOR);
        settings.save();
        assertFalse(Files.exists(this.file));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "[]", "{", "{\"backdrop\":{},\"color\":[]}",
        "{\"backdrop\":\"moon\",\"color\":\"blue\"}"})
    void whatCannotBeReadIsTheDefault(String content) throws IOException {
        Files.createDirectories(this.file.getParent());
        Files.writeString(this.file, content);
        assertDefaults(BackdropSettings.at(this.file));
    }

    private static void assertDefaults(BackdropSettings settings) {
        assertSame(SceneBackdrop.PANEL, settings.backdrop());
        assertEquals(BackdropSettings.DEFAULT_COLOR, settings.color());
    }
}

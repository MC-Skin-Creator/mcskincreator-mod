/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ServerSettingsTest {
    @TempDir
    Path folder;

    @Test
    void theFileIsWrittenToBeFound() {
        Path file = this.folder.resolve("config").resolve(ServerSettings.FILE_NAME);
        assertTrue(ServerSettings.at(file).automaticSkins());
        assertTrue(Files.isRegularFile(file));
        assertTrue(ServerSettings.at(file).automaticSkins());
    }

    @Test
    void aServerCanRefuse() throws IOException {
        Path file = this.folder.resolve(ServerSettings.FILE_NAME);
        Files.writeString(file, "{\"automaticSkins\": false}");
        assertFalse(ServerSettings.at(file).automaticSkins());
    }

    @Test
    void aFileThatCannotBeReadRefuses() throws IOException {
        Path file = this.folder.resolve(ServerSettings.FILE_NAME);
        Files.writeString(file, "automaticSkins = false");
        assertFalse(ServerSettings.at(file).automaticSkins());
    }
}

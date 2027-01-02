/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The size the player chose, which has to be there the next time and never cost an opening. */
class InterfaceSettingsTest {
    @TempDir
    Path folder;

    @Test
    void aFirstOpeningIsAutomatic() {
        assertEquals(EditorScale.AUTOMATIC, settings().scale());
    }

    @Test
    void theChoiceIsThereTheNextTime() {
        settings().setScale(3);
        assertEquals(3, settings().scale());
        settings().setScale(EditorScale.AUTOMATIC);
        assertEquals(EditorScale.AUTOMATIC, settings().scale());
    }

    @Test
    void aBrokenFileIsTheDefaults() throws IOException {
        for (String broken : new String[] {"", "{", "[]", "{\"scale\":\"big\"}", "{\"scale\":-4}", "{}"}) {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), broken);
            assertEquals(EditorScale.AUTOMATIC, settings().scale(), "reading " + broken);
        }
    }

    @Test
    void theOtherPlayersAreShownUnlessToldNotTo() {
        assertTrue(settings().showsOthers());
        settings().setScale(2);
        settings().setShowsOthers(false);
        assertFalse(settings().showsOthers());
        assertEquals(2, settings().scale(), "one choice does not undo another");
        settings().setScale(3);
        assertFalse(settings().showsOthers());
    }

    private Path file() {
        return this.folder.resolve("mcskincreator").resolve("interface.json");
    }

    private InterfaceSettings settings() {
        return new InterfaceSettings(file());
    }
}

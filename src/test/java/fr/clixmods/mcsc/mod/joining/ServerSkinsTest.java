/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.joining;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What was chosen for which server, and above all what was not: that is what sends nothing. */
class ServerSkinsTest {
    @TempDir
    Path folder;

    @Test
    void nothingChosenIsNothingToWear() {
        assertEquals(Optional.empty(), skins().onJoining("play.example.net", false));
        assertFalse(Files.exists(file()), "reading must not write");
    }

    @Test
    void aChoiceIsForItsServerAloneAndIsThereTheNextTime() {
        skins().choose("play.example.net", "Example", "knight");

        assertEquals(Optional.of("knight"), skins().onJoining("play.example.net", false));
        assertEquals(Optional.empty(), skins().onJoining("play.example.net:25566", false));
        assertEquals(Optional.empty(), skins().onJoining("other.example.net", false));
        assertEquals(List.of(new ServerSkins.Choice("play.example.net", "Example", "knight")), skins().choices());
    }

    @Test
    void theOtherServersWearTheirSkinOnlyWhenOneWasChosen() {
        skins().choose("play.example.net", "Example", "knight");
        skins().chooseElsewhere("plain");

        assertEquals(Optional.of("plain"), skins().onJoining("other.example.net", false));
        assertEquals(Optional.of("knight"), skins().onJoining("play.example.net", false));

        skins().chooseElsewhere(null);
        assertEquals(Optional.empty(), skins().onJoining("other.example.net", false));
    }

    @Test
    void aTransferOnlyAnswersToAChoiceMadeForWhereItLeads() {
        skins().chooseElsewhere("plain");
        skins().choose("mini.example.net", "Mini", "knight");

        assertEquals(Optional.empty(), skins().onJoining("lobby.example.net", true));
        assertEquals(Optional.of("knight"), skins().onJoining("mini.example.net", true));
    }

    @Test
    void takingTheChoiceBackLeavesNothing() {
        skins().choose("play.example.net", "Example", "knight");
        skins().choose("play.example.net", "Example", null);

        assertEquals(Optional.empty(), skins().onJoining("play.example.net", false));
        assertEquals(List.of(), skins().choices());
    }

    @Test
    void aSkinThatIsGoneIsChosenNowhere() {
        ServerSkins skins = skins();
        skins.choose("a", "A", "knight");
        skins.choose("b", "B", "miner");
        skins.chooseElsewhere("knight");

        skins.forget("knight");
        assertNull(skins().of("a"));
        assertNull(skins().elsewhere());
        assertEquals("miner", skins().of("b"));

        skins.chooseElsewhere("plain");
        skins.keepOnly(Set.of("plain"));
        assertEquals(List.of(), skins().choices());
        assertEquals("plain", skins().elsewhere());
    }

    @Test
    void anAddressIsWrittenOneWay() {
        assertEquals("play.example.net", ServerSkins.address("Play.Example.NET", 25565));
        assertEquals("play.example.net", ServerSkins.address("play.example.net.", 25565));
        assertEquals("play.example.net:25566", ServerSkins.address("play.example.net", 25566));
    }

    @Test
    void aBrokenFileChoosesNothing() throws IOException {
        Files.createDirectories(file().getParent());
        for (String broken : new String[] {"", "{", "[]", "{\"servers\":3}", "{\"servers\":[3]}", "{\"elsewhere\":{}}",
                "{\"elsewhere\":\" \"}", "{\"servers\":[{\"address\":\"a\"},{\"skin\":\"b\"}]}"}) {
            Files.writeString(file(), broken);
            assertEquals(Optional.empty(), skins().onJoining("a", false), "reading " + broken);
        }
    }

    private Path file() {
        return this.folder.resolve("mcskincreator").resolve(ServerSkins.FILE_NAME);
    }

    private ServerSkins skins() {
        return ServerSkins.at(file());
    }
}

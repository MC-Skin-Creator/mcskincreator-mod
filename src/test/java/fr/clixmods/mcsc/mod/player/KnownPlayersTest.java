/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.clixmods.mcsc.mod.player.KnownPlayers.Player;

/** The list of players kept on the machine: its order, its length, and what a bad file does. */
class KnownPlayersTest {
    @TempDir
    private Path folder;

    private Path file() {
        return this.folder.resolve("mcskincreator").resolve(KnownPlayers.FILE_NAME);
    }

    private static List<String> keys(KnownPlayers players) {
        return players.all().stream().map(Player::key).toList();
    }

    @Test
    void theListIsFoundAgainLatestFirst() {
        KnownPlayers players = new KnownPlayers(file());
        players.add(new Player("a", "Notch"));
        players.add(new Player("b", "jeb_"));
        players.add(new Player("a", "Notch"));
        assertEquals(List.of(new Player("a", "Notch"), new Player("b", "jeb_")), new KnownPlayers(file()).all());
    }

    @Test
    void aNewNameIsFollowedAndKeepsThePlace() {
        KnownPlayers players = new KnownPlayers(file());
        players.add(new Player("a", "Notch"));
        players.add(new Player("b", "jeb_"));
        players.rename("a", "Markus");
        players.rename("gone", "Nobody");
        assertEquals(List.of(new Player("b", "jeb_"), new Player("a", "Markus")), new KnownPlayers(file()).all());
    }

    @Test
    void aPlayerRemovedStaysAway() {
        KnownPlayers players = new KnownPlayers(file());
        players.add(new Player("a", "Notch"));
        players.remove("a");
        assertEquals(List.of(), new KnownPlayers(file()).all());
    }

    @Test
    void theOldestMakesWay() {
        KnownPlayers players = new KnownPlayers(null);
        for (int index = 0; index <= KnownPlayers.MAX; index++) {
            players.add(new Player("p" + index, "p" + index));
        }
        assertEquals(KnownPlayers.MAX, players.all().size());
        assertFalse(keys(players).contains("p0"));
    }

    @Test
    void anUnreadableFileIsAnEmptyList() throws IOException {
        Files.createDirectories(file().getParent());
        Files.writeString(file(), "{not a list");
        KnownPlayers players = new KnownPlayers(file());
        assertEquals(List.of(), players.all());
        players.add(new Player("a", "Notch"));
        assertEquals(List.of("a"), keys(new KnownPlayers(file())));
    }
}

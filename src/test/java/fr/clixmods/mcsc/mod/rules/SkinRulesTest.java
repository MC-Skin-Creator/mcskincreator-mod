/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.clixmods.mcsc.mod.rules.Condition.Kind;
import fr.clixmods.mcsc.mod.rules.Condition.Material;
import fr.clixmods.mcsc.mod.rules.Condition.Piece;

class SkinRulesTest {
    private static final SkinRule NIGHT = new SkinRule("1", Condition.of(Kind.NIGHT), "skin-a");
    private static final SkinRule HURT = new SkinRule("2", Condition.of(Kind.HEALTH).withAmount(5), "skin-b");
    private static final SkinRule HELMET = new SkinRule("3",
            Condition.of(Kind.WEARING).withPiece(Piece.HEAD).withMaterial(Material.DIAMOND), "skin-a");

    @TempDir
    Path folder;

    private Path file() {
        return this.folder.resolve("config").resolve(SkinRules.FILE_NAME);
    }

    @Test
    void theRulesAreFoundAgainInOrder() {
        SkinRules rules = SkinRules.at(file());
        assertTrue(rules.enabled());
        assertFalse(rules.shown(), "nobody else sees them until the player asks");
        assertTrue(rules.received());
        rules.setShown(true);
        rules.setReceived(false);
        rules.put(NIGHT);
        rules.put(HURT);
        rules.put(HELMET);
        rules.moveUp("3");
        rules.setEnabled(false);

        SkinRules again = SkinRules.at(file());
        assertEquals(List.of(NIGHT, HELMET, HURT), again.rules());
        assertFalse(again.enabled());
        assertTrue(again.shown());
        assertFalse(again.received());
        assertEquals(List.of(), again.active());
    }

    @Test
    void anEditedRuleKeepsItsPlace() {
        SkinRules rules = SkinRules.at(file());
        rules.put(NIGHT);
        rules.put(HURT);
        SkinRule changed = new SkinRule("1", Condition.of(Kind.RAIN), "skin-c");
        rules.put(changed);
        assertEquals(List.of(changed, HURT), rules.rules());
        rules.remove("1");
        rules.moveUp("2");
        assertEquals(List.of(HURT), rules.rules());
    }

    @Test
    void everyChangeIsSeen() {
        SkinRules rules = SkinRules.at(file());
        int before = rules.revision();
        rules.put(NIGHT);
        assertTrue(rules.revision() > before);
    }

    @Test
    void aRuleFromANewerVersionIsLeftOut() throws IOException {
        Files.createDirectories(file().getParent());
        Files.writeString(file(), """
                {"v":1,"enabled":true,"rules":[
                  {"id":"9","when":"full_moon","skin":"skin-a"},
                  {"id":"8","when":"wearing","piece":"tail","material":"iron","skin":"skin-a"},
                  {"id":"1","when":"night","skin":"skin-a"}]}""");
        assertEquals(List.of(NIGHT), SkinRules.at(file()).rules());
    }

    @Test
    void aBrokenFileIsNoRule() throws IOException {
        Files.createDirectories(file().getParent());
        Files.writeString(file(), "{\"rules\":[{");
        assertEquals(List.of(), SkinRules.at(file()).rules());
    }
}

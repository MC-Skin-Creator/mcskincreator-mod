/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

import fr.clixmods.mcsc.mod.ui.Capitals;
import fr.clixmods.mcsc.mod.ui.panel.ScenePanel;
import fr.clixmods.mcsc.mod.ui.window.ModalWindow;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every language has room for its words: no label of the mod's is cut short, runs out of what
 * holds it or lies on another one, in the editor and in its windows, on the two commonest screens.
 */
class LanguageRoomTest {
    /** The editor in a 1920 by 1080 and a 1280 by 720 window, as width, height and GUI scale. */
    private static final int[][] SCREENS = {{960, 540, 2}, {640, 360, 2}};

    /**
     * What is cut by design, in every language: the two status lines of the texture editor, which
     * say less as it narrows, and a category or an avatar style too long for its line or its tile,
     * which slides under the pointer.
     */
    private static final List<String> MAY_BE_CUT = List.of("gesture.mcskincreator.sheet",
            "empty.mcskincreator.recent_colors", "category.mcskincreator.", "avatar.mcskincreator.");

    static List<String> languages() {
        return Languages.shipped();
    }

    @ParameterizedTest
    @MethodSource("languages")
    void everyLabelFits(String language) throws IOException {
        Translations.install(language);
        Map<String, String> labels = labels(language);
        Set<String> faults = new TreeSet<>();
        for (int[] screen : SCREENS) {
            for (ScenePanel.View view : ScenePanel.View.values()) {
                EditorPreview preview = new EditorPreview(language, true)
                        .withCatalog(EditorPreview.sampleCatalog()).withLayers(5);
                preview.chrome().scene().show(view);
                check(preview, screen, view.name(), labels, faults);
            }
            Map<String, ModalWindow> windows = WindowPreviewTest.windows();
            windows.putAll(WindowPreviewTest.pictureWindows());
            for (Map.Entry<String, ModalWindow> window : windows.entrySet()) {
                check(new EditorPreview(language).withWindow(window.getValue()), screen, window.getKey(),
                        labels, faults);
            }
        }
        assertEquals(Set.of(), faults, language);
    }

    /** The mod's own strings by what they read as, headings in capitals included. */
    private static Map<String, String> labels(String language) throws IOException {
        Map<String, String> labels = new HashMap<>();
        try (InputStream stream = GameAssets.open("assets/mcskincreator/lang/" + language + ".json")) {
            Language.loadFromJson(stream, (key, text) -> {
                labels.put(text, key);
                labels.put(Capitals.of(Component.literal(text)), key);
            });
        }
        return labels;
    }

    private static void check(EditorPreview preview, int[] screen, String shown, Map<String, String> labels,
                              Set<String> faults) {
        String where = " (" + shown + ", " + screen[0] + "x" + screen[1] + ")";
        List<ImageCanvas.Written> written = preview.writtenAt(screen[0], screen[1], screen[2]);
        for (int index = 0; index < written.size(); index++) {
            ImageCanvas.Written one = written.get(index);
            if (one.room() >= 0) {
                String key = labels.get(one.text());
                if (key != null && MAY_BE_CUT.stream().noneMatch(key::startsWith)) {
                    faults.add("cut to " + one.room() + " pixels: " + key + where);
                }
                continue;
            }
            if (one.inSight() && one.clippedSideways()) {
                faults.add("runs out of its place: " + one.text() + where);
            }
            for (ImageCanvas.Written other : written.subList(index + 1, written.size())) {
                if (one.covers(other)) {
                    faults.add("one on the other: " + one.text() + " / " + other.text() + where);
                }
            }
        }
    }
}

/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.style.Surface;
import net.minecraft.network.chat.Component;

/**
 * Paragraphs, and the framed note a paragraph becomes when it is a warning.
 *
 * <p>Here rather than inside one window because two of them need it: the prose windows
 * are all text, and the export window has to say, under its cards, why a card it is not
 * showing is not there. A second copy of the wrapping would be a second place for the
 * height and the drawing to disagree, and they disagree invisibly — as a paragraph
 * clipped by one row.
 *
 * <p>A note is a slot with a band down its left flank and a heading of its own, never
 * a coloured border: state never travels by border in this interface.
 */
public final class Prose {
    /** Closing marks, small kana and the long vowel: a row never starts with one. */
    private static final String NEVER_FIRST = "、。，．：；！？）」』】》〉”’…ー々ぁぃぅぇぉっゃゅょゎァィゥェォッャュョヮ,.:;!?)%";
    /** Opening marks: a row never ends with one. */
    private static final String NEVER_LAST = "（「『【《〈“‘(";

    private Prose() {
    }

    /**
     * Wraps a paragraph to {@code room} pixels.
     *
     * <p>The game can wrap text itself, but only straight onto the screen; a window
     * needs the row count first, to know how tall it is before it draws anything.
     */
    public static List<String> wrap(Canvas canvas, Component text, int room) {
        return wrap(text, room, canvas::textWidth);
    }

    /** The same, for a paragraph drawn at the small size. */
    public static List<String> wrapSmall(Canvas canvas, Component text, int room) {
        return wrap(text, room, canvas::smallTextWidth);
    }

    private static List<String> wrap(Component text, int room, ToIntFunction<String> width) {
        List<String> rows = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.getString().split(" ")) {
            String joint = current.isEmpty() ? "" : " ";
            for (String piece : pieces(word)) {
                String candidate = current + joint + piece;
                if (width.applyAsInt(candidate) > room && !current.isEmpty()) {
                    rows.add(current.toString());
                    current = new StringBuilder(piece);
                } else {
                    current = new StringBuilder(candidate);
                }
                joint = "";
            }
        }
        rows.add(current.toString());
        return rows;
    }

    /**
     * The parts a word may be broken into at the end of a row: itself alone, unless it holds
     * Chinese or Japanese, which are written without spaces and break between any two characters.
     */
    static List<String> pieces(String word) {
        List<String> pieces = new ArrayList<>();
        int start = 0;
        for (int at = word.offsetByCodePoints(0, word.isEmpty() ? 0 : 1); at < word.length(); ) {
            int before = word.codePointBefore(at);
            int after = word.codePointAt(at);
            if ((ideographic(before) || ideographic(after))
                    && NEVER_LAST.indexOf(before) < 0 && NEVER_FIRST.indexOf(after) < 0) {
                pieces.add(word.substring(start, at));
                start = at;
            }
            at += Character.charCount(after);
        }
        pieces.add(word.substring(start));
        return pieces;
    }

    /** Chinese characters, kana, and the full-width punctuation written among them. Not Korean, which has spaces. */
    private static boolean ideographic(int codepoint) {
        return codepoint >= 0x2E80 && codepoint < 0xA000 || codepoint >= 0xF900 && codepoint < 0xFB00
                || codepoint >= 0xFF00 && codepoint < 0xFFF0 || codepoint >= 0x20000 && codepoint < 0x32000;
    }

    /** How much of a body's width a note's text gets, the band and its gutter aside. */
    public static int noteRoom(int width) {
        return width - Metrics.BAND - Metrics.PAD;
    }

    /** How tall the framed note holding {@code rows} rows is. */
    public static int noteHeight(Canvas canvas, int rows) {
        return rows * (canvas.lineHeight() + 1) + canvas.lineHeight() + Metrics.PAD_TIGHT * 3;
    }

    /** Draws the framed note: the band, the heading, then the rows. */
    public static void drawNote(Canvas canvas, int x, int y, int width, List<String> rows) {
        int height = noteHeight(canvas, rows.size());
        Surface.slot(canvas, x, y, width, height);
        canvas.fill(x + Metrics.SLOT_INSET, y + Metrics.SLOT_INSET,
                Metrics.BAND, height - Metrics.SLOT_INSET * 2, Palette.INK_HOVERED);

        int textX = x + Metrics.BAND + Metrics.PAD;
        canvas.text(Component.translatable("gui.mcskincreator.warning"),
                textX, y + Metrics.PAD_TIGHT, Palette.INK_HOVERED);

        int rowY = y + Metrics.PAD_TIGHT + canvas.lineHeight() + Metrics.PAD_TIGHT;
        for (String row : rows) {
            canvas.text(Component.literal(row), textX, rowY, Palette.INK_MUTED);
            rowY += canvas.lineHeight() + 1;
        }
    }
}

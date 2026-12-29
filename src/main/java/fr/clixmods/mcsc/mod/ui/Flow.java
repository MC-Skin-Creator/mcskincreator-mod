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

import fr.clixmods.mcsc.mod.style.Metrics;

/**
 * Controls side by side, on as many lines as the room asks for.
 *
 * <p>A Minecraft screen has no layout, so every strip of controls used to do this
 * arithmetic for itself, and each of them gave up the same way: what did not fit on its
 * one line was left out. A control that is missing in a small window and there in a large
 * one is a control a player cannot be told about, so a strip goes on to a second line
 * instead.
 *
 * <p>Each control keeps the width it was given and is cut to the room only when it is
 * wider than all of it.
 */
public final class Flow {
    /** The edge the controls start from. */
    public enum From {
        LEFT, RIGHT
    }

    private Flow() {
    }

    /** What goes on each line, in the order the controls were given. */
    public static <T extends Element> List<List<T>> lines(List<T> controls, int room) {
        List<List<T>> lines = new ArrayList<>();
        List<T> line = new ArrayList<>();
        int taken = 0;
        for (T control : controls) {
            if (!line.isEmpty() && taken + Metrics.SEGMENT_GAP + control.width() > room) {
                lines.add(line);
                line = new ArrayList<>();
                taken = 0;
            }
            taken += (line.isEmpty() ? 0 : Metrics.SEGMENT_GAP) + control.width();
            line.add(control);
        }
        if (!line.isEmpty()) {
            lines.add(line);
        }
        return lines;
    }

    /** How wide a line of controls is, the gaps between them included. */
    public static int width(List<? extends Element> line) {
        int total = 0;
        for (Element control : line) {
            total += control.width();
        }
        return total + Math.max(0, line.size() - 1) * Metrics.SEGMENT_GAP;
    }

    /** How tall that many lines are, each {@code height} tall. */
    public static int height(int lines, int height) {
        return lines * height + Math.max(0, lines - 1) * Metrics.SEGMENT_GAP;
    }

    /** Places one line against an edge of the room. */
    public static void place(List<? extends Element> line, From from,
                             int left, int right, int top, int height) {
        int cursorX = from == From.LEFT ? left : Math.max(left, right - width(line));
        for (Element control : line) {
            int width = Math.max(1, Math.min(control.width(), right - cursorX));
            control.setBounds(cursorX, top, width, height);
            cursorX += width + Metrics.SEGMENT_GAP;
        }
    }
}

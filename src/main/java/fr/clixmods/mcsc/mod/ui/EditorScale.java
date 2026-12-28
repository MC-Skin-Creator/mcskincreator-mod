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

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

/**
 * The scale the editor draws itself at, which is its own and not the player's.
 *
 * <p>This screen is a workbench, not a menu. A menu needs six buttons legible from the
 * sofa; this needs three columns, a grid of thumbnails, a stack of layers and four
 * settings at once, and at the GUI scale most people play at it would get 480 by 270
 * pixels to do that in. So it takes the window's scale for as long as it is open, and
 * gives the player's back when it closes.
 *
 * <h2>Which scale</h2>
 *
 * <p>The player's choice when they made one, from the size menu of the top bar or with
 * Ctrl and the plus, minus and zero keys. Otherwise the <strong>largest</strong> scale
 * that still leaves the editor {@value #DESIGN_ROWS} rows and {@value #DESIGN_COLUMNS}
 * columns of its own pixels, and never less than {@value #SMALLEST_READABLE}: below it a
 * letter is eight screen pixels tall, which is a size nobody reads.
 *
 * <p>Any whole scale will do, odd ones included. The secondary text used to be the font
 * at a half, which only lands on the screen's grid at an even scale, so a 1440p window
 * was given the scale of a 1080p one and an interface a quarter smaller than it should
 * have been. {@link fr.clixmods.mcsc.mod.style.SmallText} now works its size out from
 * the scale instead, in whole screen pixels at every one of them.
 *
 * <table border="1">
 *   <caption>What automatic comes to, on the windows people have</caption>
 *   <tr><th>window</th><th>scale</th><th>the editor's own pixels</th></tr>
 *   <tr><td>1280 x 720</td><td>2</td><td>640 x 360</td></tr>
 *   <tr><td>1366 x 768</td><td>2</td><td>683 x 384</td></tr>
 *   <tr><td>1600 x 900</td><td>2</td><td>800 x 450</td></tr>
 *   <tr><td>1920 x 1080</td><td>2</td><td>960 x 540</td></tr>
 *   <tr><td>2560 x 1440</td><td>3</td><td>853 x 480</td></tr>
 *   <tr><td>3440 x 1440</td><td>3</td><td>1147 x 480</td></tr>
 *   <tr><td>3840 x 2160</td><td>4</td><td>960 x 540</td></tr>
 * </table>
 *
 * <p>It is the player's setting, so three rules come with taking it:
 *
 * <ul>
 *   <li>never above what the window can carry — {@link Window#calculateScale} says what
 *       that is, and it is the game's own idea of what this window can hold;</li>
 *   <li>always restored, in {@code removed()}, which the game calls whenever this
 *       screen goes away for any reason;</li>
 *   <li>re-applied on every layout, because a window resize makes the game recompute
 *       the scale from the options and quietly undo this.</li>
 * </ul>
 */
public final class EditorScale {
    /** The rows and columns automatic keeps for the editor before it grows the scale. */
    public static final int DESIGN_ROWS = 480;
    public static final int DESIGN_COLUMNS = 800;

    /** Below this a letter is eight screen pixels tall. The player may still ask for it. */
    public static final int SMALLEST_READABLE = 2;

    /** The choice that is not a scale: let the window decide. */
    public static final int AUTOMATIC = 0;

    /** The player's own scale, as the game last set it. Zero while nothing is taken. */
    private int playersOwn;
    /** The scale this set last, which is how a scale the game set is told from it. */
    private int taken;

    /**
     * Takes the scale, if it is not already the one the editor wants.
     *
     * @param chosen the player's choice, or {@link #AUTOMATIC}
     * @return true when the scale moved, which means whatever size the caller was told
     *     about is now stale
     */
    public boolean apply(Minecraft client, int chosen) {
        if (client == null) {
            return false;
        }
        Window window = client.getWindow();
        // The scale is a double before 1.21.6 and an int from it; it only ever holds a
        // whole number, so the cast reads the same value on every target.
        int current = (int) window.getGuiScale();
        if (current != this.taken) {
            // Not a scale this set: the first opening, or a resize, after which the game
            // recomputed it from the options. Either way it is the player's.
            this.playersOwn = current;
        }
        this.taken = scaleFor(window.getWidth(), window.getHeight(), highest(window), chosen);
        if (current == this.taken) {
            return false;
        }
        window.setGuiScale(this.taken);
        return true;
    }

    /** Gives it back. Called from {@code removed()}, so it happens however the screen ends. */
    public void restore(Minecraft client) {
        if (client == null || this.playersOwn == 0) {
            return;
        }
        Window window = client.getWindow();
        // Never more than the window holds now: it may have shrunk while the editor was
        // open, to a size where the player's scale and the editor's were the same one.
        int back = Math.min(this.playersOwn, highest(window));
        if ((int) window.getGuiScale() != back) {
            window.setGuiScale(back);
        }
        this.playersOwn = 0;
        this.taken = 0;
    }

    /** What the size menu offers in this window: automatic, then every scale it holds. */
    public static List<Integer> choices(Minecraft client) {
        return choices(client == null ? SMALLEST_READABLE : highest(client.getWindow()));
    }

    static List<Integer> choices(int highest) {
        List<Integer> choices = new ArrayList<>();
        choices.add(AUTOMATIC);
        for (int scale = 1; scale <= highest; scale++) {
            choices.add(scale);
        }
        return choices;
    }

    private static int highest(Window window) {
        return Math.max(1, window.calculateScale(0, false));
    }

    /**
     * The scale of a window, worked out from numbers alone so that a table can check it.
     *
     * @param windowWidth  the window's width in screen pixels
     * @param windowHeight its height
     * @param highest      the largest scale the game says this window holds
     * @param chosen       the player's choice, or {@link #AUTOMATIC}
     */
    public static int scaleFor(int windowWidth, int windowHeight, int highest, int chosen) {
        int limit = Math.max(1, highest);
        if (chosen > AUTOMATIC) {
            return Math.min(chosen, limit);
        }
        int best = SMALLEST_READABLE;
        for (int scale = best + 1; scale <= limit; scale++) {
            if (windowHeight / scale >= DESIGN_ROWS && windowWidth / scale >= DESIGN_COLUMNS) {
                best = scale;
            }
        }
        return Math.min(best, limit);
    }

    /**
     * The next size up or down from the one on screen, for the keyboard.
     *
     * @param current the scale in force now, whether it was chosen or automatic
     * @param step    1 for larger, -1 for smaller
     */
    public static int step(int current, int step, int highest) {
        return Math.max(1, Math.min(Math.max(1, highest), current + step));
    }
}

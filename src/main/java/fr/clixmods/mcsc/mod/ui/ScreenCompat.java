/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

//? if fabric {
import net.fabricmc.fabric.api.client.screen.v1.Screens;
//?}
import net.minecraft.client.Minecraft;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.9 {
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.input.InputQuirks;
//?}
//? if >=26.3 {
/*import com.mojang.blaze3d.Blaze3D;
import org.lwjgl.sdl.SDLKeyboard;
*///?} elif >=1.21.11 {
import net.minecraft.util.Util;
//?} else {
/*import net.minecraft.Util;
*///?}
//? if <26.3 {
import org.lwjgl.glfw.GLFW;
//?}

/**
 * The calls outside drawing whose names differ between the supported Minecraft versions.
 *
 * <p>All are plain renames with identical behavior, so they are isolated here
 * rather than scattered as conditionals across the screens that use them. Anything
 * that behaves the same on every target belongs in normal shared code, not in here.
 */
public final class ScreenCompat {
    private ScreenCompat() {
    }

    /** {@code Minecraft#setScreen} became {@code setScreenAndShow} in 26.x. */
    static void setScreen(Minecraft client, Screen screen) {
        //? if >=26.1 {
        /*client.setScreenAndShow(screen);
        *///?} else {
        client.setScreen(screen);
        //?}
    }

    //? if fabric {
    /** {@code Screens#getButtons} became {@code getWidgets} in Fabric screen API v5. */
    static List<AbstractWidget> widgets(Screen screen) {
        //? if >=26.1 {
        /*return Screens.getWidgets(screen);
        *///?} else {
        return Screens.getButtons(screen);
        //?}
    }
    //?}

    /**
     * {@code Util.getPlatform().openUri} moved to {@code Blaze3D.openUri} in 26.3. The
     * {@code Util} class itself moved from {@code net.minecraft} to
     * {@code net.minecraft.util} in 1.21.11, which is why its import is versioned too.
     */
    public static void openUri(URI uri) {
        //? if >=26.3 {
        /*Blaze3D.openUri(uri);
        *///?} else {
        Util.getPlatform().openUri(uri);
        //?}
    }

    /**
     * {@code Util.getPlatform().openPath} moved to {@code Blaze3D.openPath} in 26.3, and
     * did not exist yet in 1.20.1, which only opens a {@code File}.
     */
    public static void openPath(Path path) {
        //? if >=26.3 {
        /*Blaze3D.openPath(path);
        *///?} elif >=1.21 {
        Util.getPlatform().openPath(path);
        //?} else {
        /*Util.getPlatform().openFile(path.toFile());
        *///?}
    }

    /**
     * The game's text input, opened and closed on behalf of {@code screen}. Only from
     * 26.3, whose SDL sends no character until it is open. Before it, GLFW always sends
     * them and there is nothing to do.
     */
    static TypingSession.Input textInput(Screen screen) {
        return new TypingSession.Input() {
            @Override
            public void open() {
                //? if >=26.3 {
                /*Minecraft.getInstance().onTextInputFocusChange(screen, true);
                *///?}
            }

            @Override
            public void close() {
                //? if >=26.3 {
                /*Minecraft.getInstance().onTextInputFocusChange(screen, false);
                *///?}
            }

            @Override
            public void area(int x, int y, int width, int height) {
                // Two corners, in the pixels of the current GUI scale.
                //? if >=26.3 {
                /*Minecraft.getInstance().textInputManager().setTextInputArea(x, y, x + width, y + height);
                *///?}
            }
        };
    }

    //? if <1.21.9 {
    /*// Made once, kept for as long as the game runs.
    private static long doubleArrow;
    private static boolean doubleArrowShown;

    *///?}
    /**
     * The horizontal double arrow in place of the system's cursor, or the cursor back.
     *
     * <p>From 1.21.9 the game has its own cursors: a frame asks for one, the next frame
     * that does not gets the ordinary one, and the player's setting about them is
     * respected. Before it there is only GLFW, which keeps the last cursor it was given, so
     * this has to be called with false once the editor is gone.
     *
     * @param graphics the frame being drawn, or null outside one
     */
    //? if >=26.1 {
    /*static void resizeCursor(GuiGraphicsExtractor graphics, boolean shown) {
    *///?} else {
    static void resizeCursor(GuiGraphics graphics, boolean shown) {
    //?}
        //? if >=1.21.9 {
        if (shown && graphics != null) {
            graphics.requestCursor(CursorTypes.RESIZE_EW);
        }
        //?} else {
        /*if (shown == doubleArrowShown) {
            return;
        }
        if (shown && doubleArrow == 0L) {
            doubleArrow = GLFW.glfwCreateStandardCursor(GLFW.GLFW_HRESIZE_CURSOR);
        }
        doubleArrowShown = shown;
        // No cursor at all is GLFW's way of saying the ordinary one.
        GLFW.glfwSetCursor(Minecraft.getInstance().getWindow().getWindow(), shown ? doubleArrow : 0L);
        *///?}
    }

    /**
     * Whether shift is held: asked of the client from 1.21.9, of {@code Screen} as a
     * static before it.
     */
    public static boolean hasShiftDown() {
        // Null outside a running game: the editor's preview, in the tests.
        Minecraft client = Minecraft.getInstance();
        //? if >=1.21.9 {
        return client != null && client.hasShiftDown();
        //?} else {
        /*return client != null && Screen.hasShiftDown();
        *///?}
    }

    /** Whether a key is the paste shortcut, which is on the command key on macOS. */
    public static boolean isPaste(int key, int modifiers) {
        //? if >=1.21.9 {
        return key == InputConstants.KEY_V && (modifiers & InputQuirks.EDIT_SHORTCUT_KEY_MODIFIER) != 0;
        //?} else {
        /*// Asks the running game which modifiers are held, so there has to be one.
        return Minecraft.getInstance() != null && Screen.isPaste(key);
        *///?}
    }

    /** Whether a key is the shortcut that selects a whole field. */
    public static boolean isSelectAll(int key, int modifiers) {
        return isEditShortcut('a', InputConstants.KEY_A, key, modifiers);
    }

    /** Whether a key is the copy shortcut. */
    public static boolean isCopy(int key, int modifiers) {
        return isEditShortcut('c', InputConstants.KEY_C, key, modifiers);
    }

    /** Whether a key is the cut shortcut. */
    public static boolean isCut(int key, int modifiers) {
        return isEditShortcut('x', InputConstants.KEY_X, key, modifiers);
    }

    /** Control, or command on macOS, and the key that types {@code letter}. */
    private static boolean isEditShortcut(char letter, int place, int key, int modifiers) {
        //? if >=1.21.9 {
        boolean held = (modifiers & InputQuirks.EDIT_SHORTCUT_KEY_MODIFIER) != 0;
        //?} else {
        /*boolean held = Minecraft.getInstance() != null && Screen.hasControlDown();
        *///?}
        return held && !hasShiftDown() && !hasAltDown() && types(letter, place, key);
    }

    /**
     * Whether a key is the one marked {@code letter}. The game names a key by where a US
     * keyboard has it, so on an AZERTY one the key marked A is its Q and the one marked Z its
     * W: the letter decides, and the place only where the keyboard has no Latin letters.
     *
     * @param place the key a US keyboard has that letter on
     */
    static boolean types(char letter, int place, int key) {
        String name = keyName(key);
        boolean latin = name.length() == 1 && Character.toLowerCase(name.charAt(0)) >= 'a'
                && Character.toLowerCase(name.charAt(0)) <= 'z';
        return latin ? Character.toLowerCase(name.charAt(0)) == letter : key == place;
    }

    /**
     * What the player's keyboard writes with a key, or nothing outside a running game.
     *
     * <p>Asked of the window library, and not of {@code InputConstants}: the game keeps the
     * first answer it gets, which is wrong once the player switches to another layout.
     */
    private static String keyName(int key) {
        if (Minecraft.getInstance() == null || key < 0) {
            return "";
        }
        //? if >=26.3 {
        /*String name = SDLKeyboard.SDL_GetKeyName(SDLKeyboard.SDL_GetKeyFromScancode(key, (short) 0, false));
        *///?} else {
        String name = GLFW.glfwGetKeyName(key, -1);
        //?}
        return name == null ? "" : name;
    }

    /** What the system's clipboard holds, as text. */
    public static String clipboard() {
        Minecraft client = Minecraft.getInstance();
        return client == null ? "" : client.keyboardHandler.getClipboard();
    }

    /** Puts text on the system's clipboard. */
    public static void copy(String text) {
        Minecraft client = Minecraft.getInstance();
        if (client != null) {
            client.keyboardHandler.setClipboard(text);
        }
    }

    /** Whether alt is held, asked the same way. */
    public static boolean hasAltDown() {
        Minecraft client = Minecraft.getInstance();
        //? if >=1.21.9 {
        return client != null && client.hasAltDown();
        //?} else {
        /*return client != null && Screen.hasAltDown();
        *///?}
    }

    /**
     * The character a key stands for on the player's keyboard, or 0 where the game sends
     * the character itself: from 26.3 it sends none unless one of its own text fields has
     * the cursor.
     */
    static int character(int key) {
        //? if >=26.3 {
        /*if (key == InputConstants.KEY_ADD) {
            return '+';
        }
        if (key == InputConstants.KEY_0 || key == InputConstants.KEY_NUMPAD0) {
            // Named by what it types without shift, which is not a digit on every keyboard.
            return '0';
        }
        String name = keyName(key);
        return name.codePointCount(0, name.length()) == 1 ? name.codePointAt(0) : 0;
        *///?} else {
        return 0;
        //?}
    }
}

/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.scene;

import java.util.Locale;

/**
 * What is behind the figure in the workshop view.
 *
 * <p>The site offers a colour or one of nine landscapes it ships as images, and so does
 * the mod, under the same names. It has one more to hand: the world the player is
 * standing in, already being drawn behind the editor.
 *
 * <p>It is a separate question from the camera, and deliberately so. The in-game view
 * shows the <em>real</em> character, which is the right thing for judging a skin in
 * context and the wrong thing for judging an animation: it cannot be posed, because it
 * is a person standing in a world rather than a figure on a stand. Putting the world
 * behind the workshop figure is what keeps the animations, the zoom and the pan
 * available with the landscape behind them.
 *
 * <p>A preference, not part of the project: {@link BackdropSettings} keeps it, and a
 * skin saved while the grass was showing does not remember the grass.
 */
public enum SceneBackdrop {
    /** One flat colour, the player's to choose. Always available, and the default. */
    PANEL,

    /** The world, live, straight through the editor. */
    WORLD,

    // The site's nine landscapes, in the order its menu lists them.
    MEADOW,
    SNOW,
    CHERRY_TREES,
    JUNGLE,
    CANYON,
    LAGOON,
    CAVE,
    SWAMP,
    INFERNO;

    /** What the lang files, the picture and the settings file all call it. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The backdrop of this id, or null when there is none: a file may name anything. */
    public static SceneBackdrop byId(String id) {
        for (SceneBackdrop backdrop : values()) {
            if (backdrop.id().equals(id)) {
                return backdrop;
            }
        }
        return null;
    }

    public String labelKey() {
        return "backdrop.mcskincreator." + id();
    }

    /** Whether there has to be a world loaded for this to show anything. */
    public boolean needsWorld() {
        return this == WORLD;
    }

    /** Whether this is a picture the mod ships, at {@link #picturePath()}. */
    public boolean isLandscape() {
        return this != PANEL && this != WORLD;
    }

    /** Where a landscape's picture sits under {@code assets/mcskincreator/}. */
    public String picturePath() {
        if (!isLandscape()) {
            throw new IllegalStateException(this + " has no picture");
        }
        return "backdrops/" + id() + ".jpg";
    }

    /** Where its sketch sits: 32 by 18 pixels, to show while the picture is being read. */
    public String sketchPath() {
        return picturePath().replace(".jpg", "_small.png");
    }
}

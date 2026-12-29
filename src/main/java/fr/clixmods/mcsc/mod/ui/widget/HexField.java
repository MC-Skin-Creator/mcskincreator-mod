/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.widget;

import fr.clixmods.mcsc.mod.catalog.PickedColor;
import fr.clixmods.mcsc.mod.catalog.Rgb;
import fr.clixmods.mcsc.mod.ui.Paint;
import net.minecraft.network.chat.Component;

/**
 * A colour spelled {@code #rrggbb}, to be read, typed, or pasted from anywhere else.
 *
 * <p>It is written again when the colour is changed some other way, and never while it is
 * being typed into: what is half typed is not a colour yet, and is left alone.
 */
public class HexField extends TextInput {
    private static final int MAX_CHARS = 7;

    private final PickedColor color;
    /** The colour the text stands for, or stood for before somebody began to change it. */
    private int written;

    public HexField(PickedColor color) {
        super(Component.literal(Rgb.format(color.rgb())), MAX_CHARS,
                text -> Rgb.parse(text).ifPresent(color::take));
        this.color = color;
        this.written = color.rgb();
        setValue(Rgb.format(this.written));
    }

    @Override
    public void draw(Paint paint) {
        int now = this.color.rgb();
        if (now != this.written) {
            this.written = now;
            if (Rgb.parse(value()).orElse(-1) != now) {
                setValue(Rgb.format(now));
            }
        }
        super.draw(paint);
    }
}

/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.widget;

import java.util.function.BooleanSupplier;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;
import fr.clixmods.mcsc.mod.paint.PaintTool;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Paint;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * A button that is green while what it stands for is on, asked again at every frame: a
 * tool can be changed by its key, with no layout in between.
 */
public class ToggleButton extends PixelButton {
    /** The site's icons, side by side in {@link PaintTool}'s order. */
    public static final Identifier TOOLS = MCSkinCreatorClient.id("textures/gui/tools.png");
    private static final int ICON = 16;

    private final BooleanSupplier on;
    private final PaintTool tool;

    public ToggleButton(Component label, BooleanSupplier on, Runnable action) {
        super(label, Style.TAB, action);
        this.on = on;
        this.tool = null;
    }

    private ToggleButton(PaintTool tool, BooleanSupplier on, Runnable action) {
        super(Component.empty(), Style.TAB, action);
        this.on = on;
        this.tool = tool;
        this.width = Metrics.TAB_HEIGHT;
        this.height = Metrics.TAB_HEIGHT;
        withTooltip(Component.translatable(tool.labelKey()));
    }

    /** A drawing tool, shown by its icon and named by its tooltip. */
    public static ToggleButton tool(PaintTool tool, BooleanSupplier on, Runnable action) {
        return new ToggleButton(tool, on, action);
    }

    @Override
    public void draw(Paint paint) {
        setActive(this.on.getAsBoolean());
        super.draw(paint);
        if (this.tool == null || !visible()) {
            return;
        }
        Canvas canvas = paint.canvas();
        int count = PaintTool.values().length;
        canvas.blit(TOOLS, this.x + (this.width - ICON) / 2,
                this.y + (this.height - ICON) / 2 + (pressed() ? 1 : 0), ICON, ICON,
                this.tool.ordinal() * ICON, 0, ICON, ICON, count * ICON, ICON);
    }
}

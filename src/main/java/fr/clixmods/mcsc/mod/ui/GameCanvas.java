/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
//~ figure
package fr.clixmods.mcsc.mod.ui;

import java.util.List;

//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.resources.Identifier;
//? if >=1.21.6 {
import net.minecraft.client.renderer.RenderPipelines;
import org.joml.Matrix3x2fStack;
//?} elif >=1.21.2 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import fr.clixmods.mcsc.mod.scene.StateFigure;
import net.minecraft.client.renderer.RenderType;
*///?} else {
/*import com.mojang.blaze3d.vertex.PoseStack;
import fr.clixmods.mcsc.mod.scene.ModelFigure;
*///?}

import fr.clixmods.mcsc.mod.style.SmallText;

/**
 * The {@link Canvas} the game paints on, and the one file in the interface that knows
 * which Minecraft version it is compiled against.
 *
 * <p>26.x replaced immediate-mode GUI drawing with a render-state extraction pass: the
 * graphics object changed name, and so did the text calls on it. Everything else the
 * mod draws with — fills, blits, scissors, tooltips — is byte for byte the same call
 * on both targets. Wrapping the object once, here, is what keeps the rest of the
 * interface free of version conditionals: no panel, no widget and no window mentions a
 * Minecraft version.
 *
 * <p>The same goes the other way, for the targets older than 1.21.6, where the GUI was
 * still drawn immediately: a {@code PoseStack} rather than a 2D matrix stack, tooltips
 * drawn on the spot, and the figure drawn by hand rather than by the game's
 * picture-in-picture path - from its render state by {@code StateFigure} from 1.21.2,
 * by {@code ModelFigure} before render states existed. Blits took a render type from
 * 1.21.2 to 1.21.5, and before that nothing at all: the tint was the shader colour.
 */
public final class GameCanvas implements Canvas {
    //? if >=26.1 {
    /*private final GuiGraphicsExtractor graphics;
    *///?} else {
    private final GuiGraphics graphics;
    //?}

    private final Font font;
    /** What one interface pixel is on the screen, which decides the small text's size. */
    private final int guiScale;
    private int scissorDepth;

    //? if >=26.1 {
    /*public GameCanvas(GuiGraphicsExtractor graphics, Font font) {
    *///?} else {
    public GameCanvas(GuiGraphics graphics, Font font) {
    //?}
        this.graphics = graphics;
        this.font = font;
        this.guiScale = Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
    }

    @Override
    public String trimToWidth(String text, int room) {
        return this.font.plainSubstrByWidth(text, room);
    }

    @Override
    public int lineHeight() {
        return this.font.lineHeight;
    }

    @Override
    public int textWidth(Component text) {
        return this.font.width(text.getVisualOrderText());
    }

    @Override
    public int textWidth(String text) {
        return this.font.width(text);
    }

    @Override
    public int smallLineHeight() {
        return SmallText.shrink(lineHeight(), this.guiScale);
    }

    @Override
    public int smallTextWidth(Component text) {
        return SmallText.shrink(textWidth(text), this.guiScale);
    }

    @Override
    public int smallTextWidth(String text) {
        return SmallText.shrink(textWidth(text), this.guiScale);
    }

    @Override
    public String trimToSmallWidth(String text, int room) {
        return trimToWidth(text, SmallText.grow(room, this.guiScale));
    }

    @Override
    public void textSmall(Component text, int x, int y, int argb) {
        // The origin is moved to where the text goes and the matrix shrunk around it, so
        // the first letter starts on a screen pixel and every one of its own pixels
        // covers a whole number of them. The scissor in force was set in screen pixels
        // and is unaffected, because it is state and not part of the matrix.
        float shrunk = (float) SmallText.pixels(this.guiScale) / this.guiScale;
        //? if >=1.21.6 {
        Matrix3x2fStack pose = this.graphics.pose();
        pose.pushMatrix();
        pose.translate((float) x, (float) y);
        pose.scale(shrunk, shrunk);
        //?} else {
        /*PoseStack pose = this.graphics.pose();
        pose.pushPose();
        pose.translate((float) x, (float) y, 0.0F);
        pose.scale(shrunk, shrunk, 1.0F);
        *///?}
        textFlat(text, 0, 0, argb);
        //? if >=1.21.6 {
        pose.popMatrix();
        //?} else {
        /*pose.popPose();
        *///?}
    }

    /** The system's cursor as a horizontal double arrow for this frame, or as it always is. */
    void resizeCursor(boolean shown) {
        ScreenCompat.resizeCursor(this.graphics, shown);
    }

    /** Fills a rectangle. Alpha is honoured, which is what draws the window backdrop. */
    @Override
    public void fill(int x, int y, int width, int height, int argb) {
        if (width <= 0 || height <= 0) {
            return;
        }
        this.graphics.fill(x, y, x + width, y + height, argb);
    }

    @Override
    public void gradient(int x, int y, int width, int height, int top, int bottom) {
        this.graphics.fillGradient(x, y, x + width, y + height, top, bottom);
    }

    /** Text with the game's own one pixel shadow — not a copy of the site's two. */
    @Override
    public void text(Component text, int x, int y, int argb) {
        //? if >=26.1 {
        /*this.graphics.text(this.font, text, x, y, argb, true);
        *///?} else {
        this.graphics.drawString(this.font, text, x, y, argb, true);
        //?}
    }

    /** Text without a shadow, for placeholders and anything already on a flat fill. */
    @Override
    public void textFlat(Component text, int x, int y, int argb) {
        //? if >=26.1 {
        /*this.graphics.text(this.font, text, x, y, argb, false);
        *///?} else {
        this.graphics.drawString(this.font, text, x, y, argb, false);
        //?}
    }

    /**
     * A panel title: capitals, letter-spaced.
     *
     * <p>The game's font has no tracking, so the string is drawn a character at a
     * time with a pixel of air between them. It is the one place in the interface
     * that does this, and it is what makes a title read as a title without needing a
     * second font size the game does not have.
     */
    @Override
    public void textTracked(String text, int x, int y, int argb, int tracking) {
        int cursor = x;
        for (int index = 0; index < text.length(); index++) {
            String glyph = text.substring(index, index + 1);
            textFlat(Component.literal(glyph), cursor, y, argb);
            cursor += width(glyph) + tracking;
        }
    }

    @Override
    public void textTrackedDown(String text, int x, int y, int argb, int tracking) {
        // Turned about the strip's top-right corner: the line's advance runs down the
        // screen and the tops of the letters face right, as the site's vertical text.
        //? if >=1.21.6 {
        Matrix3x2fStack pose = this.graphics.pose();
        pose.pushMatrix();
        pose.translate((float) (x + lineHeight()), (float) y);
        pose.rotate((float) (Math.PI / 2));
        //?} else {
        /*PoseStack pose = this.graphics.pose();
        pose.pushPose();
        pose.translate((float) (x + lineHeight()), (float) y, 0.0F);
        pose.mulPose(new Quaternionf().rotateZ((float) (Math.PI / 2)));
        *///?}
        textTracked(text, 0, 0, argb, tracking);
        //? if >=1.21.6 {
        pose.popMatrix();
        //?} else {
        /*pose.popPose();
        *///?}
    }

    /** Width {@link #textTracked} will take. */
    @Override
    public int trackedWidth(String text, int tracking) {
        int total = 0;
        for (int index = 0; index < text.length(); index++) {
            total += width(text.substring(index, index + 1)) + tracking;
        }
        return Math.max(0, total - tracking);
    }

    private int width(String glyph) {
        return this.font.width(glyph);
    }

    @Override
    public void textCentered(Component text, int centerX, int y, int argb) {
        //? if >=26.1 {
        /*this.graphics.centeredText(this.font, text, centerX, y, argb);
        *///?} else {
        this.graphics.drawCenteredString(this.font, text, centerX, y, argb);
        //?}
    }

    /**
     * Text that has to survive being laid over the scene.
     *
     * <p>A shadow is enough over a panel because a panel is one flat dark colour.
     * Over the preview the background is sky and landscape, so the letter is ringed
     * with black on all four sides instead — the site does the same, for the same
     * reason.
     */
    @Override
    public void textRinged(Component text, int x, int y, int argb) {
        textFlat(text, x - 1, y, 0xFF000000);
        textFlat(text, x + 1, y, 0xFF000000);
        textFlat(text, x, y - 1, 0xFF000000);
        textFlat(text, x, y + 1, 0xFF000000);
        textFlat(text, x, y, argb);
    }

    /**
     * Draws part of a texture, stretching the source rectangle to the target one.
     *
     * <p>Callers scale by whole factors only. Nothing here enforces that, because a
     * fractional scale is a design mistake rather than a runtime one — the rule
     * lives where the sizes are chosen.
     */
    @Override
    public void blit(Identifier texture, int x, int y, int width, int height,
                     float u, float v, int sourceWidth, int sourceHeight,
                     int textureWidth, int textureHeight) {
        //? if >=1.21.6 {
        this.graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v,
                width, height, sourceWidth, sourceHeight, textureWidth, textureHeight);
        //?} elif >=1.21.2 {
        /*this.graphics.blit(RenderType::guiTextured, texture, x, y, u, v,
                width, height, sourceWidth, sourceHeight, textureWidth, textureHeight);
        *///?} else {
        /*this.graphics.blit(texture, x, y, width, height, u, v,
                sourceWidth, sourceHeight, textureWidth, textureHeight);
        *///?}
    }

    /**
     * Draws one of the game's own interface sprites at the size asked for.
     *
     * <p>The game knows which sprites are nine-sliced and which tile, and scales their
     * borders itself, so this never stretches a corner — which is the whole reason the
     * editor draws with vanilla sprites rather than with rectangles of its own.
     */
    @Override
    public void sprite(Identifier sprite, int x, int y, int width, int height) {
        if (width > 0 && height > 0) {
            //? if >=1.21.6 {
            this.graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
            //?} elif >=1.21.2 {
            /*this.graphics.blitSprite(RenderType::guiTextured, sprite, x, y, width, height);
            *///?} elif >=1.20.2 {
            /*this.graphics.blitSprite(sprite, x, y, width, height);
            *///?} else {
            /*// 1.20.1 has no sprite atlas: the sprite is its own texture, drawn whole.
            this.graphics.blit(spriteTexture(sprite), x, y, width, height, 0, 0,
                    width, height, width, height);
            *///?}
        }
    }

    /** The same, tinted — which is how a sprite is dimmed when its control is off. */
    @Override
    public void spriteTinted(Identifier sprite, int x, int y, int width, int height, int tint) {
        if (width > 0 && height > 0) {
            //? if >=1.21.6 {
            this.graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height, tint);
            //?} elif >=1.21.2 {
            /*this.graphics.blitSprite(RenderType::guiTextured, sprite, x, y, width, height, tint);
            *///?} else {
            /*tint(tint);
            sprite(sprite, x, y, width, height);
            untint();
            *///?}
        }
    }

    /** The same, tinted — which is also how an icon is dimmed when it is disabled. */
    @Override
    public void blitTinted(Identifier texture, int x, int y, int width, int height,
                           float u, float v, int sourceWidth, int sourceHeight,
                           int textureWidth, int textureHeight, int tint) {
        //? if >=1.21.6 {
        this.graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v,
                width, height, sourceWidth, sourceHeight, textureWidth, textureHeight, tint);
        //?} elif >=1.21.2 {
        /*this.graphics.blit(RenderType::guiTextured, texture, x, y, u, v,
                width, height, sourceWidth, sourceHeight, textureWidth, textureHeight, tint);
        *///?} else {
        /*tint(tint);
        blit(texture, x, y, width, height, u, v, sourceWidth, sourceHeight, textureWidth, textureHeight);
        untint();
        *///?}
    }

    //? if <1.21.2 {
    /*// Before 1.21.2 a blit takes no colour: the tint is the shader's, set around it.
    private void tint(int argb) {
        this.graphics.setColor((argb >> 16 & 0xFF) / 255.0F, (argb >> 8 & 0xFF) / 255.0F,
                (argb & 0xFF) / 255.0F, (argb >>> 24) / 255.0F);
    }

    private void untint() {
        this.graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
    *///?}
    //? if <1.20.2 {
    /*private static Identifier spriteTexture(Identifier sprite) {
        return sprite.withPath("textures/gui/sprites/" + sprite.getPath() + ".png");
    }
    *///?}

    /** Text broken onto as many lines as it needs to stay within {@code lineWidth}. */
    @Override
    public void textWrapped(Component text, int x, int y, int lineWidth, int argb) {
        //? if >=26.1 {
        /*this.graphics.textWithWordWrap(this.font, text, x, y, lineWidth, argb);
        *///?} else {
        this.graphics.drawWordWrap(this.font, text, x, y, lineWidth, argb);
        //?}
    }

    /** How tall {@link #textWrapped} will be, so a caller can place it from its foot. */
    @Override
    public int wrappedHeight(Component text, int lineWidth) {
        return this.font.split(text, Math.max(1, lineWidth)).size() * this.font.lineHeight;
    }

    /**
     * Draws one of the game's own widgets.
     *
     * <p>The editor draws its panels itself, in an order it decides, so a vanilla
     * widget added to the screen the usual way would be painted over by whatever came
     * after it. Calling it from here instead puts it exactly where it belongs in that
     * order - which is what lets the player model sit on the scene with the tool
     * strips over it and the panels beside it.
     */
    @Override
    public void widget(Renderable widget, int mouseX, int mouseY, float delta) {
        //? if >=26.4 {
        /*widget.extractRenderState(this.graphics);
        *///?} elif >=26.1 {
        /*widget.extractRenderState(this.graphics, mouseX, mouseY, delta);
        *///?} else {
        widget.render(this.graphics, mouseX, mouseY, delta);
        //?}
    }

    /**
     * The game's own picture-in-picture path, the one the inventory portrait goes
     * through. 26.x renamed it along with everything else that draws.
     */
    @Override
    public void entity(AvatarRenderState state, float scale, Vector3f translation,
                       Quaternionf rotation, Quaternionf overrideCameraAngle,
                       int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        //? if >=26.1 {
        /*this.graphics.entity(state, scale, translation, rotation, overrideCameraAngle,
                x, y, x + width, y + height);
        *///?} elif >=1.21.6 {
        this.graphics.submitEntityRenderState(state, scale, translation, rotation,
                overrideCameraAngle, x, y, x + width, y + height);
        //?} elif >=1.21.2 {
        /*StateFigure.draw(this.graphics, state, scale, translation, rotation, x, y, width, height);
        *///?} else {
        /*ModelFigure.draw(this.graphics, state, scale, translation, rotation, x, y, width, height);
        *///?}
    }

    /**
     * Clips to a rectangle until the matching {@link #popScissor()}.
     *
     * <p>The game intersects with whatever is already clipped, so a scrolling list
     * inside a collapsed panel cannot paint outside the panel.
     */
    @Override
    public void pushScissor(int x, int y, int width, int height) {
        this.graphics.enableScissor(x, y, x + width, y + height);
        this.scissorDepth++;
    }

    @Override
    public void popScissor() {
        if (this.scissorDepth > 0) {
            this.scissorDepth--;
            this.graphics.disableScissor();
        }
    }

    @Override
    public void startAbove() {
        //? if >=1.21.6 {
        this.graphics.nextStratum();
        //?} else {
        /*// Texts wait for the end of the frame, so they are drawn before it moves nearer. It is
        // never moved back: the pose lasts one frame, and what comes later goes over the rest.
        this.graphics.flush();
        this.graphics.pose().translate(0, 0, 1);
        *///?}
    }

    /** Queues a tooltip for this frame; the game draws it above everything else. */
    @Override
    public void tooltip(List<Component> lines, int mouseX, int mouseY) {
        if (!lines.isEmpty()) {
            //? if >=1.21.6 {
            this.graphics.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
            //?} else {
            /*// Drawn on the spot: the editor asks for it last, so nothing paints over it.
            this.graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            *///?}
        }
    }
}

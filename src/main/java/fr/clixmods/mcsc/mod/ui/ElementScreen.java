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
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import com.mojang.blaze3d.platform.InputConstants;

import fr.clixmods.mcsc.mod.style.Tiles;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.window.ModalWindow;
import net.minecraft.client.KeyMapping;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.9 {
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * A screen made of the mod's own {@link Element}s over the world, with one window at a time.
 *
 * <p>It turns the game's input and drawing, whose signatures changed several times across the
 * supported versions, into the few questions a screen of the mod answers: what is on it,
 * where it goes, and what to do with a press that none of it took. The editor came before
 * this class and does the same for itself, with an answer or two more.
 *
 * <p>Nothing is painted behind the elements: what is behind them is the picture.
 */
abstract class ElementScreen extends Screen {
    protected final Toasts toasts = new Toasts();

    private final EditorScale scale = new EditorScale();
    private final TypingSession typing = new TypingSession(ScreenCompat.textInput(this));
    private ModalWindow window;
    private Element focused;
    private Element pressed;
    /** Where the pointer was at the last step of a drag across the world. */
    private double dragX;
    private double dragY;

    protected ElementScreen(Component title) {
        super(title);
    }

    // ------------------------------------------------------------------ what a screen answers

    /** Everything that can be pressed when no window is open, front to back. */
    protected abstract List<Element> controls();

    protected abstract void layoutControls(Canvas canvas);

    /** @param paint the frame, the pointer included */
    protected abstract void drawControls(Paint paint);

    /** Whether this frame is left without anything of the interface's. */
    protected boolean bare() {
        return false;
    }

    /** A press that landed on no control. */
    protected void pressWorld(double mouseX, double mouseY, int button) {
    }

    protected void dragWorld(double mouseX, double mouseY, double dragX, double dragY, int button) {
    }

    protected void releaseWorld(double mouseX, double mouseY, int button) {
    }

    /** The wheel, over nothing that scrolls. */
    protected void scrollWorld(double mouseX, double mouseY, double amount) {
    }

    /** A key nothing on the screen had a use for. @return whether it did something */
    protected boolean shortcut(int key, boolean control, boolean shift) {
        return false;
    }

    /**
     * A key going down or coming up, for the screen that listens to the game's own controls.
     *
     * @param is whether it is the key the player gave to that control
     */
    protected void gameKey(Predicate<KeyMapping> is, boolean down) {
    }

    /** Escape, with no window and no menu left to close. */
    protected void escape() {
        onClose();
    }

    // ------------------------------------------------------------------ layout and windows

    @Override
    protected void init() {
        if (this.scale.apply(this.minecraft, InterfaceSettings.get().scale())) {
            this.width = this.minecraft.getWindow().getGuiScaledWidth();
            this.height = this.minecraft.getWindow().getGuiScaledHeight();
        }
        Tiles.ensureRegistered();
        relayout();
    }

    /** Laying out only asks the font how wide a label is, so the canvas has nothing to draw on. */
    protected final void relayout() {
        Canvas canvas = new GameCanvas(null, this.font);
        layoutControls(canvas);
        if (this.window != null) {
            this.window.layout(canvas, this.width, this.height, this::closeWindow);
        }
    }

    protected final ModalWindow window() {
        return this.window;
    }

    protected final void open(ModalWindow opened) {
        ModalWindow left = this.window;
        this.window = opened;
        this.focused = opened == null ? null : opened.initialFocus();
        this.pressed = null;
        if (left != null && left != opened) {
            left.dismissed();
        }
        if (opened != null) {
            opened.reset();
        }
        relayout();
    }

    protected final void closeWindow() {
        open(this.window == null ? null : this.window.returnsTo());
    }

    private List<Element> targets() {
        return this.window != null ? this.window.children() : controls();
    }

    // ------------------------------------------------------------------ drawing

    // The game's backdrop blurs the world and covers it. Its signature is why this is here
    // four times; doing nothing is what all four are for.
    //? if >=26.4 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        paint(new GameCanvas(graphics, this.font), graphics.mouseX(), graphics.mouseY());
    }
    *///?} elif >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        paint(new GameCanvas(graphics, this.font), mouseX, mouseY);
    }
    *///?} elif >=1.20.2 {
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        paint(new GameCanvas(graphics, this.font), mouseX, mouseY);
    }
    //?} else {
    /*@Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        paint(new GameCanvas(graphics, this.font), mouseX, mouseY);
    }
    *///?}

    private void paint(Canvas canvas, int mouseX, int mouseY) {
        List<Element> targets = targets();
        boolean blocked = targets.stream().anyMatch(Element::overlayActive);
        Paint paint = new Paint(canvas, mouseX, mouseY, System.currentTimeMillis(), this.focused, blocked);
        frame(mouseX, mouseY, blocked);
        if (bare()) {
            return;
        }
        drawControls(paint);
        if (this.window != null) {
            canvas.startAbove();
            this.window.draw(paint, this.width, this.height);
        }
        for (Element element : targets) {
            if (element.overlayActive()) {
                canvas.startAbove();
                element.drawOverlay(paint.unblocked());
            }
        }
        this.toasts.draw(canvas, this.width, this.height, paint.time());
        if (!blocked) {
            for (Element element : targets) {
                if (element.contains(mouseX, mouseY) && !element.tooltip().isEmpty()) {
                    canvas.tooltip(element.tooltip(), mouseX, mouseY);
                    break;
                }
            }
        }
        this.typing.follow(typingTarget());
    }

    /** Called at the start of every frame. {@code blocked} while an open menu owns the pointer. */
    protected void frame(int mouseX, int mouseY, boolean blocked) {
    }

    /** Whether the pointer is on the world, and neither on a control nor under a window. */
    protected final boolean overWorld(double mouseX, double mouseY) {
        return this.window == null && this.pressed == null
                && controls().stream().noneMatch(element -> element.contains(mouseX, mouseY));
    }

    // ------------------------------------------------------------------ the game's input events

    //? if >=1.21.9 {
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        return press(event.x(), event.y(), event.button());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return drag(event.x(), event.y(), event.button(), dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return release(event.x(), event.y(), event.button());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return keyDown(event.key(), event.modifiers(), (event.modifiers() & InputConstants.MOD_SHIFT) != 0,
                mapping -> mapping.matches(event));
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        gameKey(mapping -> mapping.matches(event), false);
        return super.keyReleased(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return typed(event.codepoint(), () -> super.charTyped(event));
    }
    //?} else {
    /*@Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return press(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return drag(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return release(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        // InputConstants names the shift bit from 1.21.9 on; before it, the bit is GLFW's.
        return keyDown(key, modifiers, (modifiers & org.lwjgl.glfw.GLFW.GLFW_MOD_SHIFT) != 0,
                mapping -> mapping.matches(key, scancode));
    }

    @Override
    public boolean keyReleased(int key, int scancode, int modifiers) {
        gameKey(mapping -> mapping.matches(key, scancode), false);
        return super.keyReleased(key, scancode, modifiers);
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        return typed(character, () -> super.charTyped(character, modifiers));
    }
    *///?}

    //? if >=1.20.2 {
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return scroll(mouseX, mouseY, scrollY);
    }
    //?} else {
    /*@Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        return scroll(mouseX, mouseY, scrollY);
    }
    *///?}

    // ------------------------------------------------------------------ the pointer

    private boolean press(double mouseX, double mouseY, int button) {
        List<Element> targets = targets();
        for (Element element : targets) {
            if (!element.overlayActive()) {
                continue;
            }
            if (element instanceof Dropdown<?> dropdown
                    && dropdown.overlayMouseDown(mouseX, mouseY, new GameCanvas(null, this.font))) {
                relayout();
                return true;
            }
            if (element.overlayContains(mouseX, mouseY)) {
                return true;
            }
        }
        if (this.window != null && this.window.pressOutside(mouseX, mouseY)) {
            return true;
        }
        for (Element element : targets) {
            if (element.mouseDown(mouseX, mouseY, button)) {
                if (element.clickSound()) {
                    playClick();
                }
                this.pressed = element;
                // Nothing keeps the focus of a press but a field: the space bar moves the
                // camera, and would press the last button again.
                this.focused = element.capturesTyping() ? element : null;
                blurEverythingBut(targets, element);
                return true;
            }
        }
        this.focused = null;
        blurEverythingBut(targets, null);
        if (this.window != null) {
            if (this.window.barMouseDown(mouseX, mouseY)) {
                relayout();
            }
        } else if (controls().stream().noneMatch(element -> element.contains(mouseX, mouseY))) {
            this.dragX = mouseX;
            this.dragY = mouseY;
            pressWorld(mouseX, mouseY, button);
        }
        return true;
    }

    private static void blurEverythingBut(List<Element> targets, Element keep) {
        for (Element element : targets) {
            if (element != keep) {
                element.blur();
            }
        }
    }

    /** The game's own button click. Its pitch of 1 is the default from 26.4, and no argument. */
    private void playClick() {
        //? if >=26.4 {
        /*this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
        *///?} else {
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        //?}
    }

    private boolean drag(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.window != null && this.window.draggingBar()) {
            if (this.window.barMouseDrag(mouseY)) {
                relayout();
            }
        } else if (this.pressed != null) {
            this.pressed.mouseDrag(mouseX, mouseY, dragX, dragY, button);
        } else if (this.window == null) {
            // Measured here: the game's own count begins at the last frame, so on a slow one
            // it holds the way the pointer came before it was pressed.
            dragWorld(mouseX, mouseY, mouseX - this.dragX, mouseY - this.dragY, button);
            this.dragX = mouseX;
            this.dragY = mouseY;
        }
        return true;
    }

    private boolean release(double mouseX, double mouseY, int button) {
        if (this.window != null && this.window.releaseClosesWindow(mouseX, mouseY)) {
            closeWindow();
            return true;
        }
        if (this.window != null) {
            this.window.barMouseUp();
        }
        if (this.pressed != null) {
            Element released = this.pressed;
            this.pressed = null;
            released.mouseUp(mouseX, mouseY, button);
        } else if (this.window == null) {
            releaseWorld(mouseX, mouseY, button);
        }
        return true;
    }

    private boolean scroll(double mouseX, double mouseY, double amount) {
        if (this.window != null) {
            if (this.window.scroll(amount)) {
                relayout();
            }
            return true;
        }
        List<Element> targets = targets();
        for (Element element : targets) {
            if (element.overlayActive()) {
                element.overlayScroll(amount);
                return true;
            }
        }
        for (Element element : targets) {
            if (element.contains(mouseX, mouseY) && element.scroll(mouseX, mouseY, amount)) {
                return true;
            }
        }
        if (overWorld(mouseX, mouseY)) {
            scrollWorld(mouseX, mouseY, amount);
        }
        return true;
    }

    // ------------------------------------------------------------------ the keyboard

    private boolean keyDown(int key, int modifiers, boolean shift, Predicate<KeyMapping> is) {
        Element target = typingTarget();
        if (target != null && target.keyDown(key, modifiers)
                || this.focused != null && this.focused.keyDown(key, modifiers)) {
            return true;
        }
        if (key == InputConstants.KEY_ESCAPE) {
            for (Element element : targets()) {
                if (element.overlayActive()) {
                    element.closeOverlay();
                    return true;
                }
            }
            if (this.window != null) {
                closeWindow();
            } else {
                escape();
            }
            return true;
        }
        if (key == InputConstants.KEY_TAB) {
            moveFocus(shift ? -1 : 1);
            return true;
        }
        if (this.focused != null && !this.focused.capturesTyping()
                && (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_SPACE)) {
            if (this.focused.activate() && this.focused.clickSound()) {
                playClick();
            }
            return true;
        }
        if (target != null || this.window != null) {
            return false;
        }
        if (shortcut(key, (modifiers & InputConstants.MOD_CONTROL) != 0, shift)) {
            return true;
        }
        gameKey(is, true);
        return true;
    }

    private boolean typed(int codepoint, BooleanSupplier unhandled) {
        Element target = typingTarget();
        if (target != null && target.charTyped(codepoint)) {
            relayout();
            return true;
        }
        return unhandled.getAsBoolean();
    }

    private Element typingTarget() {
        for (Element element : targets()) {
            if (element.capturesTyping()) {
                return element;
            }
        }
        return null;
    }

    private void moveFocus(int direction) {
        List<Element> ring = new ArrayList<>(targets());
        ring.removeIf(element -> !element.focusable());
        this.focused = ring.isEmpty() ? null
                : ring.get(Math.floorMod(ring.indexOf(this.focused) + direction, ring.size()));
    }

    @Override
    public void removed() {
        super.removed();
        this.typing.end();
        this.scale.restore(this.minecraft);
        if (this.window != null) {
            this.window.dismissed();
        }
    }

    @Override
    public void onClose() {
        ScreenCompat.setScreen(this.minecraft, null);
    }
}

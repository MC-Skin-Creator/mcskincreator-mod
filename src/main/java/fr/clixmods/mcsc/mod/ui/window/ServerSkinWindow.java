/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.ui.window;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import fr.clixmods.mcsc.mod.joining.ServerSkins;
import fr.clixmods.mcsc.mod.project.SavedSkin;
import fr.clixmods.mcsc.mod.skin.ProjectJson;
import fr.clixmods.mcsc.mod.skin.SkinThumbnails;
import fr.clixmods.mcsc.mod.style.Metrics;
import fr.clixmods.mcsc.mod.style.Palette;
import fr.clixmods.mcsc.mod.ui.Canvas;
import fr.clixmods.mcsc.mod.ui.Paint;
import fr.clixmods.mcsc.mod.ui.Prose;
import fr.clixmods.mcsc.mod.ui.widget.Dropdown;
import fr.clixmods.mcsc.mod.ui.widget.PixelButton;
import fr.clixmods.mcsc.mod.ui.widget.SkinRow;
import net.minecraft.network.chat.Component;

/**
 * Which saved skin to wear on which server.
 *
 * <p>One menu for the server, opened on the one picked in the game's list, and under it the
 * player's skins. Pressing one chooses it at once, pressing it again takes the choice back,
 * and pointing at one shows it on the figure, see {@link SideWindow}.
 *
 * <p>The menu ends on the servers with no choice of their own. What happens there is the
 * one thing nobody would guess, so it is written under the menu rather than left to a
 * tooltip: the account keeps the last skin it was given, for want of a better one.
 */
public class ServerSkinWindow extends SideWindow<SavedSkin> {
    /** A server to choose for; an address of null stands for every server without a choice. */
    public record Server(String address, String name) {
        public static final Server ELSEWHERE = new Server(null, "");
    }

    private final Supplier<SkinsWindow.Library> library;
    private final ServerSkins choices;
    private final List<Server> servers;
    private final SkinThumbnails thumbnails;
    private final boolean signedIn;
    private final Runnable relayout;
    private Server server;

    /**
     * @param servers  the servers of the player's list
     * @param opened   the one picked there, or null for none
     * @param signedIn whether this session can send a skin at all, said when it cannot
     */
    public ServerSkinWindow(Supplier<SkinsWindow.Library> library, ServerSkins choices, List<Server> servers,
                            Server opened, SkinThumbnails thumbnails, boolean signedIn, Runnable relayout,
                            Consumer<SavedSkin> onPoint) {
        super("window.mcskincreator.server_skin", null, onPoint);
        this.library = library;
        this.choices = choices;
        this.servers = offered(servers, choices);
        this.server = opened != null ? opened : this.servers.get(0);
        this.thumbnails = thumbnails;
        this.signedIn = signedIn;
        this.relayout = relayout;
    }

    /**
     * The servers of the list, then those that have a skin and left it, since a choice that
     * cannot be seen cannot be taken back, then all the others.
     */
    private static List<Server> offered(List<Server> listed, ServerSkins choices) {
        List<Server> offered = new ArrayList<>();
        for (Server server : listed) {
            if (offered.stream().noneMatch(known -> known.address().equals(server.address()))) {
                offered.add(server);
            }
        }
        for (ServerSkins.Choice choice : choices.choices()) {
            if (offered.stream().noneMatch(known -> known.address().equals(choice.address()))) {
                offered.add(new Server(choice.address(), choice.name()));
            }
        }
        offered.add(Server.ELSEWHERE);
        return offered;
    }

    private static Component name(Server server) {
        return server.address() == null
                ? Component.translatable("server_skin.mcskincreator.elsewhere")
                : Component.literal(server.name());
    }

    private String chosen() {
        return this.server.address() == null ? this.choices.elsewhere() : this.choices.of(this.server.address());
    }

    private void choose(String skinId) {
        if (this.server.address() == null) {
            this.choices.chooseElsewhere(skinId);
        } else {
            this.choices.choose(this.server.address(), this.server.name(), skinId);
        }
        this.relayout.run();
    }

    /** The skins that can be worn: a project with nothing on it yet is not one. */
    private List<SavedSkin> skins() {
        return this.library.get().skins().stream()
                .filter(skin -> ProjectJson.layerCount(skin.data()) > 0).toList();
    }

    /** What will happen on joining, for the choice as it is. */
    private Component what() {
        if (!this.signedIn) {
            return Component.translatable("server_skin.mcskincreator.no_session");
        }
        boolean elsewhere = this.server.address() == null;
        if (chosen() != null) {
            return Component.translatable(elsewhere
                    ? "server_skin.mcskincreator.what_elsewhere" : "server_skin.mcskincreator.what");
        }
        return Component.translatable(!elsewhere && this.choices.elsewhere() != null
                ? "server_skin.mcskincreator.falls_back" : "server_skin.mcskincreator.nothing");
    }

    private int noteHeight(Canvas canvas, int width) {
        return Prose.wrap(canvas, what(), width).size() * (canvas.lineHeight() + 1) + Metrics.PAD;
    }

    @Override
    protected int bandHeight(Canvas canvas, int width) {
        return Metrics.TAB_HEIGHT + Metrics.PAD;
    }

    @Override
    protected void layoutBand(Canvas canvas, int left, int top, int width) {
        Dropdown<Server> menu = new Dropdown<>(this.servers, ServerSkinWindow::name, () -> this.server, picked -> {
            this.server = picked;
            reset();   // another choice is looked for from the top of the list
            this.relayout.run();
        }, any -> true).inScreen(bodyTop() + bodyHeight());
        menu.setBounds(left, top, width, Metrics.TAB_HEIGHT);
        addChild(menu);
    }

    @Override
    protected int contentHeight(Canvas canvas) {
        return noteHeight(canvas, bodyWidth())
                + Math.max(canvas.lineHeight() * 2, skins().size() * (SkinRow.HEIGHT + Metrics.PAD_TIGHT));
    }

    @Override
    protected void layoutBody(Canvas canvas, int left, int top, int width) {
        int cursorY = top + noteHeight(canvas, width);
        String chosen = chosen();
        for (SavedSkin skin : skins()) {
            boolean worn = skin.id().equals(chosen);
            SkinRow row = new SkinRow(skin, this.thumbnails, () -> choose(worn ? null : skin.id()));
            if (worn) {
                row.setChosen(true).withSubtitle(Component.translatable("server_skin.mcskincreator.chosen"),
                        Palette.LIME);
            }
            row.withTooltip(Component.translatable(worn
                    ? "server_skin.mcskincreator.take_back.tooltip" : "server_skin.mcskincreator.choose.tooltip"));
            row.setBounds(left, cursorY, width, SkinRow.HEIGHT);
            addEntry(row, skin);
            cursorY += SkinRow.HEIGHT + Metrics.PAD_TIGHT;
        }
    }

    @Override
    protected void drawBody(Paint paint, int left, int top, int width) {
        Canvas canvas = paint.canvas();
        int cursorY = top;
        for (String line : Prose.wrap(canvas, what(), width)) {
            canvas.text(Component.literal(line), left, cursorY,
                    this.signedIn ? Palette.INK_MUTED : Palette.INK_FAILURE);
            cursorY += canvas.lineHeight() + 1;
        }
        if (skins().isEmpty()) {
            SkinsWindow.Library state = this.library.get();
            boolean failed = !state.failure().getString().isEmpty();
            canvas.textWrapped(failed ? state.failure() : Component.translatable(state.loading()
                            ? "skins.mcskincreator.loading" : "skins.mcskincreator.empty"),
                    left, cursorY + Metrics.PAD, width, failed ? Palette.INK_FAILURE : Palette.INK_FAINT);
        }
    }

    @Override
    protected List<PixelButton> footer(Canvas canvas, Runnable close) {
        PixelButton none = new PixelButton(Component.translatable("server_skin.mcskincreator.none"),
                PixelButton.Style.NORMAL, () -> choose(null));
        none.withTooltip(Component.translatable("server_skin.mcskincreator.none.tooltip"));
        none.setEnabled(chosen() != null);
        return List.of(none, new PixelButton(Component.translatable("server_skin.mcskincreator.done"),
                PixelButton.Style.PRIMARY, close));
    }
}

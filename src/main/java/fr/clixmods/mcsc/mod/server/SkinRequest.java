/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.server;

import java.net.URI;
import java.util.Optional;
import java.util.regex.Pattern;

import fr.clixmods.mcsc.mod.skin.SkinModel;

/**
 * The one message a client sends a server: "Mojang has just taken this skin of mine, look
 * at my profile again".
 *
 * <p>It is a command, {@code /mcskincreator refresh <texture> <model>}, rather than a
 * packet of the mod's own. Every loader negotiates custom packets in its own way when a
 * player joins, and a mistake there refuses the connection; a command is part of the game,
 * goes through a proxy untouched, and the list of commands a server sends on joining
 * already says whether it has the mod.
 *
 * <p>Nothing in it is believed. The server reads the player's profile from Mojang itself:
 * the texture and the model only tell it which answer it is waiting for, because Mojang
 * can hand out the old profile for a moment after a change.
 *
 * @param texture the name of the texture on Mojang's server, which is a hash of its pixels
 * @param model   the arms it is worn with
 */
public record SkinRequest(String texture, SkinModel model) {
    /** The command, and the word after it. */
    public static final String COMMAND = "mcskincreator";
    public static final String REFRESH = "refresh";

    /** The words of the skins that follow the game: bring one in, and wear one of them. */
    public static final String KEEP = "keep";
    public static final String WEAR = "wear";
    public static final String USUAL = "usual";

    /** SHA-256 in hexadecimal, which Mojang writes without its leading zeros. */
    private static final Pattern TEXTURE = Pattern.compile("[0-9a-f]{1,64}");

    private static final String TEXTURE_HOST = "textures.minecraft.net";
    private static final String TEXTURE_PATH = "/texture/";

    private static final String CLASSIC = "classic";
    private static final String SLIM = "slim";

    public SkinRequest {
        if (!TEXTURE.matcher(texture).matches()) {
            throw new IllegalArgumentException("not a texture's name");
        }
    }

    /** What the client sends, without the slash. At most 90 characters, of the 256 allowed. */
    public String command() {
        return COMMAND + " " + REFRESH + " " + this.texture + " " + (this.model.slim() ? SLIM : CLASSIC);
    }

    /** What the client sends to wear a skin of its own that the server keeps, see {@code AutomaticSkins}. */
    public String wearCommand() {
        return COMMAND + " " + WEAR + " " + this.texture + " " + (this.model.slim() ? SLIM : CLASSIC);
    }

    /** What the client sends to wear the skin of the account again. */
    public static String wearUsualCommand() {
        return COMMAND + " " + WEAR + " " + USUAL;
    }

    /** One part of a skin for the server to keep. At most 220 characters. */
    public static String keepCommand(int index, int count, String part) {
        return COMMAND + " " + KEEP + " " + index + " " + count + " " + part;
    }

    /** The command's two arguments read back, or empty when they are not what a client sends. */
    public static Optional<SkinRequest> parse(String texture, String model) {
        if (!TEXTURE.matcher(texture).matches()) {
            return Optional.empty();
        }
        return switch (model) {
            case CLASSIC -> Optional.of(new SkinRequest(texture, SkinModel.WIDE));
            case SLIM -> Optional.of(new SkinRequest(texture, SkinModel.SLIM));
            default -> Optional.empty();
        };
    }

    /** The name of the texture at {@code address}, or empty when it is not one of Mojang's. */
    public static Optional<String> textureOf(String address) {
        try {
            URI uri = URI.create(address);
            String path = uri.getPath();
            if (!TEXTURE_HOST.equalsIgnoreCase(uri.getHost()) || path == null || !path.startsWith(TEXTURE_PATH)) {
                return Optional.empty();
            }
            String name = path.substring(TEXTURE_PATH.length());
            return TEXTURE.matcher(name).matches() ? Optional.of(name) : Optional.empty();
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }
}

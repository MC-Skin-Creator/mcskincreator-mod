/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.player;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import fr.clixmods.mcsc.mod.player.PlayerSkinException.Reason;
import fr.clixmods.mcsc.mod.skin.SkinImport;
import fr.clixmods.mcsc.mod.skin.SkinImportException;
import fr.clixmods.mcsc.mod.skin.SkinModel;

/**
 * Finds a skin from a player's name, their UUID, or the address of an image.
 *
 * <p>A name takes three requests, all of them public and none of them carrying anything of
 * the session: the name gives the UUID, the UUID gives the profile, and the profile gives the
 * skin's address and its arms. The site does the same through its own server, on routes that
 * are not part of the API the mod speaks, and that a mod has no need of: what sends the
 * browser through a server is that Mojang refuses calls from another site's page.
 *
 * <p>Reading somebody's skin changes nothing for them, nor for whoever asks: what is found is
 * handed back as pixels, and applying a skin to the account stays the export window's.
 */
public final class PlayerSkins {
    private static final String NAMES = "https://api.mojang.com/users/profiles/minecraft/";
    private static final String PROFILES = "https://sessionserver.mojang.com/session/minecraft/profile/";

    /** An answer of Mojang's in JSON is a few kilobytes. */
    private static final int MAX_JSON = 64 * 1024;
    /** How many times an image may say it has moved. */
    private static final int MAX_REDIRECTS = 3;
    /** Letters of a texture's hash kept as its name. */
    private static final int HASH_NAME = 8;

    /**
     * A skin that was found.
     *
     * @param key    what finds it again: a player's UUID, which outlives their name, or the address
     * @param name   the player's name, or what the address says of the image, maybe nothing
     * @param model  the arms: the player's own, or guessed from the picture
     * @param player whether it is a player's, so both the name and the arms are theirs
     */
    public record Found(String key, String name, SkinImport.Texture texture, SkinModel model, boolean player) {
    }

    private final Fetcher fetcher;
    private final PublicAddress.Resolver resolver;

    public PlayerSkins() {
        this(new HttpFetcher(), InetAddress::getAllByName);
    }

    PlayerSkins(Fetcher fetcher, PublicAddress.Resolver resolver) {
        this.fetcher = fetcher;
        this.resolver = resolver;
    }

    /**
     * Blocks until the skin is here, some seconds at most, so never on the client thread.
     *
     * @throws PlayerSkinException when nothing was found
     * @throws SkinImportException when what was found is not a skin
     */
    public Found find(String typed) throws PlayerSkinException, SkinImportException {
        PlayerQuery query = PlayerQuery.parse(typed);
        return switch (query.kind()) {
            case NAME -> ofPlayer(idOf(query.value()));
            case ID -> ofPlayer(query.value());
            case ADDRESS -> ofAddress(URI.create(query.value()));
        };
    }

    // ------------------------------------------------------------------ a player

    private String idOf(String name) throws PlayerSkinException {
        String json = askMojang(NAMES + name);
        try {
            JsonElement id = JsonParser.parseString(json).getAsJsonObject().get("id");
            if (id != null && PlayerQuery.isId(id.getAsString())) {
                return id.getAsString();
            }
        } catch (JsonParseException | IllegalStateException | UnsupportedOperationException malformed) {
            throw new PlayerSkinException(Reason.UNAVAILABLE, malformed);
        }
        throw new PlayerSkinException(Reason.UNAVAILABLE);
    }

    private Found ofPlayer(String id) throws PlayerSkinException, SkinImportException {
        PlayerProfile profile;
        try {
            profile = PlayerProfile.parse(askMojang(PROFILES + id));
        } catch (IllegalArgumentException malformed) {
            throw new PlayerSkinException(Reason.UNAVAILABLE, malformed);
        }
        if (profile.skin().isEmpty()) {
            throw new PlayerSkinException(Reason.NO_SKIN);
        }
        Fetcher.Response image = mojang(profile.skin().get(), SkinImport.MAX_BYTES);
        if (image.status() != 200) {
            throw new PlayerSkinException(Reason.UNAVAILABLE);
        }
        return new Found(id, profile.name(), SkinImport.read(image.body()), profile.model(), true);
    }

    /** One of Mojang's JSON answers about a player. */
    private String askMojang(String address) throws PlayerSkinException {
        Fetcher.Response response = mojang(address, MAX_JSON);
        return switch (response.status()) {
            case 200 -> new String(response.body(), StandardCharsets.UTF_8);
            // Which of the three says "nobody" has changed over the years.
            case 204, 400, 404 -> throw new PlayerSkinException(Reason.UNKNOWN_PLAYER);
            default -> throw new PlayerSkinException(Reason.UNAVAILABLE);
        };
    }

    private Fetcher.Response mojang(String address, int maxBytes) throws PlayerSkinException {
        Fetcher.Response response;
        try {
            response = this.fetcher.get(URI.create(address), maxBytes);
        } catch (IOException cause) {
            throw new PlayerSkinException(Reason.OFFLINE, cause);
        }
        if (response.status() == 429) {
            throw new PlayerSkinException(Reason.RATE_LIMITED);
        }
        return response;
    }

    // ------------------------------------------------------------------ an address

    private Found ofAddress(URI typed) throws PlayerSkinException, SkinImportException {
        URI address = PlayerProfile.isTexture(typed) ? URI.create(PlayerProfile.secure(typed)) : typed;
        SkinImport.Texture texture = SkinImport.read(image(address));
        return new Found(address.toString(), nameOf(address), texture,
                SkinImport.modelOf(texture.pixels()), false);
    }

    /** Reads the image, going through the redirects by hand so that each is checked. */
    private byte[] image(URI typed) throws PlayerSkinException {
        URI address = typed;
        try {
            for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
                if (!PublicAddress.allows(address, this.resolver)) {
                    throw new PlayerSkinException(Reason.ADDRESS_REFUSED);
                }
                Fetcher.Response response = this.fetcher.get(address, SkinImport.MAX_BYTES);
                switch (response.status()) {
                    case 200 -> {
                        return response.body();
                    }
                    case 301, 302, 303, 307, 308 -> {
                        if (response.location() == null) {
                            throw new PlayerSkinException(Reason.ADDRESS_UNREACHABLE);
                        }
                        address = address.resolve(response.location());
                    }
                    case 429 -> throw new PlayerSkinException(Reason.RATE_LIMITED);
                    default -> throw new PlayerSkinException(Reason.ADDRESS_UNREACHABLE);
                }
            }
        } catch (IllegalArgumentException malformed) {
            // A redirect to something that is no address, left out of the log with the rest.
            throw new PlayerSkinException(Reason.ADDRESS_UNREACHABLE);
        } catch (IOException cause) {
            throw new PlayerSkinException(Reason.ADDRESS_UNREACHABLE, cause);
        }
        throw new PlayerSkinException(Reason.ADDRESS_UNREACHABLE);
    }

    /** The image's file name without its extension; the start of its hash for one of Mojang's. */
    private static String nameOf(URI address) {
        String path = address.getPath();
        String last = path.substring(path.lastIndexOf('/') + 1);
        if (PlayerProfile.isTexture(address)) {
            return last.substring(0, Math.min(HASH_NAME, last.length())).toLowerCase(Locale.ROOT);
        }
        return last;
    }
}

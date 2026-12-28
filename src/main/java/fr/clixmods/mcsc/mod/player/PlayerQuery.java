/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.player;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What somebody typed to find a skin, told apart by its shape as the site does: a name, a
 * UUID with or without its dashes, or the address of an image. The address of a player's
 * page on NameMC is their name.
 *
 * @param value the name, the 32 digits of the UUID, or the address
 */
record PlayerQuery(Kind kind, String value) {
    enum Kind {
        NAME, ID, ADDRESS
    }

    /** Old accounts have names shorter than the three letters asked for today. */
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final Pattern ID = Pattern.compile("[0-9a-f]{32}");
    private static final Pattern DASHED_ID =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private static final Pattern NAMEMC_PAGE = Pattern.compile("/profile/([A-Za-z0-9_]{1,16})(?:\\.\\d+)?/?");

    static PlayerQuery parse(String typed) throws PlayerSkinException {
        String text = typed.strip();
        if (NAME.matcher(text).matches()) {
            return new PlayerQuery(Kind.NAME, text);
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (isId(lower) || DASHED_ID.matcher(lower).matches()) {
            return new PlayerQuery(Kind.ID, lower.replace("-", ""));
        }
        URI uri;
        try {
            uri = new URI(text);
        } catch (URISyntaxException malformed) {
            throw new PlayerSkinException(PlayerSkinException.Reason.QUERY);
        }
        if (uri.getScheme() == null || uri.getHost() == null) {
            throw new PlayerSkinException(PlayerSkinException.Reason.QUERY);
        }
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        if (host.equals("namemc.com") || host.endsWith(".namemc.com")) {
            Matcher page = NAMEMC_PAGE.matcher(uri.getPath());
            if (page.matches()) {
                return new PlayerQuery(Kind.NAME, page.group(1));
            }
        }
        return new PlayerQuery(Kind.ADDRESS, text);
    }

    static boolean isId(String text) {
        return ID.matcher(text).matches();
    }
}

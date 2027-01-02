/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.player;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import fr.clixmods.mcsc.mod.player.PlayerSkinException.Reason;
import fr.clixmods.mcsc.mod.skin.SkinImport;
import fr.clixmods.mcsc.mod.skin.SkinImportException;
import fr.clixmods.mcsc.mod.skin.SkinModel;

/** Finding a skin, against a Mojang and a web made up here: nothing leaves the machine. */
class PlayerSkinsTest {
    private static final String NOTCH = "069a79f444e94726a5befca90e38aaf5";
    private static final String NAME = "https://api.mojang.com/users/profiles/minecraft/";
    private static final String PROFILE = "https://sessionserver.mojang.com/session/minecraft/profile/";
    private static final String TEXTURE = "https://textures.minecraft.net/texture/292009a4925b58f0";

    /** What each address answers. One that is not here does not answer at all. */
    private final Map<String, Fetcher.Response> answers = new HashMap<>();
    private final List<String> asked = new ArrayList<>();

    private final PlayerSkins players = new PlayerSkins((address, maxBytes) -> {
        this.asked.add(address.toString());
        Fetcher.Response answer = this.answers.get(address.toString());
        if (answer == null) {
            throw new IOException("unreachable");
        }
        return answer;
    }, host -> new InetAddress[] {InetAddress.getByName(host.equals("inside.example") ? "10.0.0.1" : "93.184.215.14")});

    private static Fetcher.Response ok(byte[] body) {
        return new Fetcher.Response(200, body, null);
    }

    private static Fetcher.Response ok(String body) {
        return ok(body.getBytes(StandardCharsets.UTF_8));
    }

    private static Fetcher.Response status(int status) {
        return new Fetcher.Response(status, new byte[0], null);
    }

    private static Fetcher.Response moved(String location) {
        return new Fetcher.Response(302, new byte[0], location);
    }

    private static String profile(String name, String textures) {
        String value = Base64.getEncoder().encodeToString(textures.getBytes(StandardCharsets.UTF_8));
        return "{\"id\":\"" + NOTCH + "\",\"name\":\"" + name + "\",\"properties\":[{\"name\":\"textures\",\"value\":\""
                + value + "\"}]}";
    }

    private static String wearing(String metadata) {
        return "{\"textures\":{\"SKIN\":{\"url\":\"" + TEXTURE.replace("https:", "http:") + "\"" + metadata + "}}}";
    }

    /** A picture opaque everywhere, so its arms look classic. */
    private static byte[] png(int width, int height) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setRGB(x, y, 0xFF336699);
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private void notchWears(String metadata) throws IOException {
        this.answers.put(NAME + "notch", ok("{\"id\":\"" + NOTCH + "\",\"name\":\"Notch\"}"));
        this.answers.put(PROFILE + NOTCH, ok(profile("Notch", wearing(metadata))));
        this.answers.put(TEXTURE, ok(png(64, 64)));
    }

    private void refuses(Reason reason, String typed) {
        assertEquals(reason,
                assertThrows(PlayerSkinException.class, () -> this.players.find(typed)).reason(), typed);
    }

    @Test
    void aNameIsFoundUnderTheNameThePlayerWrites() throws Exception {
        notchWears("");
        PlayerSkins.Found found = this.players.find(" notch ");

        assertEquals("Notch", found.name());
        assertTrue(found.player());
        assertEquals(SkinModel.WIDE, found.model());
        assertArrayEquals(SkinImport.read(png(64, 64)).pixels(), found.texture().pixels());
        assertEquals(List.of(NAME + "notch", PROFILE + NOTCH, TEXTURE), this.asked);
    }

    @Test
    void theArmsAreTheProfilesNotThePictures() throws Exception {
        // The picture is opaque all over, which would be guessed classic.
        notchWears(",\"metadata\":{\"model\":\"slim\"}");

        assertEquals(SkinModel.SLIM, this.players.find("notch").model());
    }

    @ParameterizedTest
    @ValueSource(strings = {NOTCH, "069a79f4-44e9-4726-a5be-fca90e38aaf5", "069A79F4-44E9-4726-A5BE-FCA90E38AAF5"})
    void aUuidGoesStraightToTheProfile(String typed) throws Exception {
        notchWears("");

        assertEquals("Notch", this.players.find(typed).name());
        assertEquals(PROFILE + NOTCH, this.asked.get(0));
    }

    @Test
    void anOldSkinIsUnfolded() throws Exception {
        notchWears("");
        this.answers.put(TEXTURE, ok(png(64, 32)));

        assertTrue(this.players.find("notch").texture().legacy());
    }

    @ParameterizedTest
    @ValueSource(ints = {204, 400, 404})
    void nobodyHasThatName(int status) {
        this.answers.put(NAME + "nobody", status(status));
        this.answers.put(PROFILE + NOTCH, status(status));

        refuses(Reason.UNKNOWN_PLAYER, "nobody");
        refuses(Reason.UNKNOWN_PLAYER, NOTCH);
    }

    @Test
    void aDefaultSkinIsNotAnEmptyOne() {
        this.answers.put(PROFILE + NOTCH, ok(profile("Steve", "{\"textures\":{}}")));
        refuses(Reason.NO_SKIN, NOTCH);
        this.answers.put(PROFILE + NOTCH, ok("{\"name\":\"Steve\",\"properties\":[]}"));
        refuses(Reason.NO_SKIN, NOTCH);
    }

    @Test
    void mojangSaysWhatIsWrongWithIt() throws Exception {
        refuses(Reason.OFFLINE, "notch");
        this.answers.put(NAME + "notch", status(429));
        refuses(Reason.RATE_LIMITED, "notch");
        this.answers.put(NAME + "notch", status(503));
        refuses(Reason.UNAVAILABLE, "notch");

        notchWears("");
        this.answers.put(PROFILE + NOTCH, status(429));
        refuses(Reason.RATE_LIMITED, "notch");
        this.answers.put(PROFILE + NOTCH, moved("https://example.com/"));
        refuses(Reason.UNAVAILABLE, "notch");
        notchWears("");
        this.answers.put(TEXTURE, status(404));
        refuses(Reason.UNAVAILABLE, "notch");
        this.answers.remove(TEXTURE);
        refuses(Reason.OFFLINE, "notch");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "[]", "null", "not json", "{}", "{\"id\":\"../../x\"}", "{\"id\":{}}", "{\"id\":[]}"})
    void anAnswerThatIsNoneIsMojangsFault(String body) {
        this.answers.put(NAME + "notch", ok(body));

        refuses(Reason.UNAVAILABLE, "notch");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "not json",
        "{\"textures\":[]}",
        "{\"textures\":{\"SKIN\":{\"url\":\"http://example.com/texture/1\"}}}",
        "{\"textures\":{\"SKIN\":{\"url\":\"::\"}}}",
        "{\"textures\":{\"SKIN\":{}}}"})
    void aProfileThatIsNoneIsMojangsFault(String textures) {
        this.answers.put(PROFILE + NOTCH, ok(profile("Notch", textures)));

        refuses(Reason.UNAVAILABLE, NOTCH);
        assertEquals(List.of(PROFILE + NOTCH), this.asked);
    }

    @Test
    void anAddressGivesAnImageAndItsArmsAreGuessed() throws Exception {
        this.answers.put("https://skins.example/a/knight.png?size=1", ok(png(64, 64)));
        PlayerSkins.Found found = this.players.find("https://skins.example/a/knight.png?size=1");

        assertEquals("knight.png", found.name());
        assertFalse(found.player());
        assertEquals(SkinModel.WIDE, found.model());
    }

    @ParameterizedTest
    @ValueSource(strings = {TEXTURE, "http://textures.minecraft.net/texture/292009a4925b58f0"})
    void aTextureOfMojangsIsReadOverHttps(String typed) throws Exception {
        this.answers.put(TEXTURE, ok(png(64, 64)));

        assertEquals("292009a4", this.players.find(typed).name());
        assertEquals(List.of(TEXTURE), this.asked);
    }

    @Test
    void aRedirectIsFollowedWhenItStaysPublic() throws Exception {
        this.answers.put("https://skins.example/a", moved("/b.png"));
        this.answers.put("https://skins.example/b.png", moved("https://cdn.example/c.png"));
        this.answers.put("https://cdn.example/c.png", ok(png(64, 64)));

        assertEquals("a", this.players.find("https://skins.example/a").name());
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://inside.example/a.png", "http://skins.example/a.png", "https://skins.example:8443/a.png",
        "file:///etc/passwd"})
    void aRedirectIsCheckedLikeAnAddress(String target) {
        this.answers.put("https://skins.example/a", moved(target));

        refuses(Reason.ADDRESS_REFUSED, "https://skins.example/a");
        assertEquals(List.of("https://skins.example/a"), this.asked);
    }

    @Test
    void redirectsDoNotGoRoundForever() {
        this.answers.put("https://skins.example/a", moved("/a"));

        refuses(Reason.ADDRESS_UNREACHABLE, "https://skins.example/a");
        assertEquals(4, this.asked.size());
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://inside.example/a.png", "http://skins.example/a.png", "https://me@skins.example/a.png",
        "https://skins.example:8080/a.png", "ftp://skins.example/a.png"})
    void anAddressThatIsNotPublicIsNeverAsked(String typed) {
        refuses(Reason.ADDRESS_REFUSED, typed);
        assertEquals(List.of(), this.asked);
    }

    @Test
    void anAddressWithNoImageSaysSo() {
        String address = "https://skins.example/a.png";
        refuses(Reason.ADDRESS_UNREACHABLE, address);
        this.answers.put(address, status(404));
        refuses(Reason.ADDRESS_UNREACHABLE, address);
        this.answers.put(address, moved(null));
        refuses(Reason.ADDRESS_UNREACHABLE, address);
        this.answers.put(address, moved("not an address"));
        refuses(Reason.ADDRESS_UNREACHABLE, address);
        this.answers.put(address, status(429));
        refuses(Reason.RATE_LIMITED, address);
    }

    @Test
    void whatIsFoundHasToBeASkin() throws Exception {
        String address = "https://skins.example/a.png";
        this.answers.put(address, ok(png(100, 100)));
        assertEquals(SkinImportException.Reason.SIZE,
                assertThrows(SkinImportException.class, () -> this.players.find(address)).reason());
        this.answers.put(address, ok("<html>"));
        assertEquals(SkinImportException.Reason.UNREADABLE,
                assertThrows(SkinImportException.class, () -> this.players.find(address)).reason());
        this.answers.put(address, ok(new byte[SkinImport.MAX_BYTES + 1]));
        assertEquals(SkinImportException.Reason.TOO_HEAVY,
                assertThrows(SkinImportException.class, () -> this.players.find(address)).reason());
    }

    @ParameterizedTest
    @CsvSource({
        "https://namemc.com/profile/Notch.1, Notch",
        "https://fr.namemc.com/profile/jeb_, jeb_"})
    void aPageOfNameMcIsAName(String typed, String name) throws Exception {
        assertEquals(new PlayerQuery(PlayerQuery.Kind.NAME, name), PlayerQuery.parse(typed));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "not a name", "aNameOfSeventeen_", "skins.example/a.png", "https://", "https:///a.png",
        "é", "mailto:me@example.com"})
    void whatIsNothingIsRefusedWithoutAsking(String typed) {
        refuses(Reason.QUERY, typed);
        assertEquals(List.of(), this.asked);
    }

    /** Addresses written as numbers: Java reads them back as the address they are. */
    @ParameterizedTest
    @ValueSource(strings = {"https://127.0.0.1/a.png", "https://[::1]/a.png", "https://[::ffff:10.0.0.1]/a.png",
        "https://192.168.1.1/a.png", "https://169.254.169.254/latest"})
    void aPrivateAddressWrittenOutIsRefused(String typed) {
        PlayerSkins real = new PlayerSkins((address, maxBytes) -> {
            throw new AssertionError("asked " + address);
        }, InetAddress::getAllByName);

        assertEquals(Reason.ADDRESS_REFUSED,
                assertThrows(PlayerSkinException.class, () -> real.find(typed)).reason());
    }
}

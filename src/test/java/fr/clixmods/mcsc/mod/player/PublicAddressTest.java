/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

/** Which addresses are out on the internet. Written as numbers, so no DNS is asked. */
class PublicAddressTest {

    @ParameterizedTest
    @CsvSource({
        "93.184.215.14, true", "172.15.0.1, true", "172.32.0.1, true", "100.63.0.1, true", "100.128.0.1, true",
        "192.0.1.1, true", "223.255.255.1, true",
        "0.0.0.0, false", "10.1.2.3, false", "127.0.0.1, false", "127.8.8.8, false", "100.64.0.1, false",
        "169.254.169.254, false", "172.16.0.1, false", "172.31.255.1, false", "192.168.0.1, false",
        "192.0.0.1, false", "198.18.0.1, false", "224.0.0.1, false", "240.0.0.1, false", "255.255.255.255, false",
        "2606:4700::6810:1, true", "64:ff9b::5db8:d70e, true",
        "::, false", "::1, false", "::127.0.0.1, false", "::ffff:192.168.0.1, false", "fe80::1, false",
        "fec0::1, false", "fc00::1, false", "fd12::1, false", "ff02::1, false", "64:ff9b::a00:1, false",
        "64:ff9b:1::a00:1, false", "2002:7f00:1::, false", "2001:0:4136:e378::1, false"})
    void onlyTheInternetIsPublic(String address, boolean expected) throws UnknownHostException {
        assertEquals(expected, PublicAddress.isPublic(InetAddress.getByName(address)));
    }

    @Test
    void oneAddressInsideIsEnoughToRefuse() throws UnknownHostException {
        InetAddress[] mixed = {InetAddress.getByName("93.184.215.14"), InetAddress.getByName("10.0.0.1")};

        assertFalse(PublicAddress.allows(URI.create("https://skins.example/a.png"), host -> mixed));
    }
}

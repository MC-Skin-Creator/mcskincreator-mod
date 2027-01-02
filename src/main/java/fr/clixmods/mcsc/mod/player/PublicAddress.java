/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.player;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Arrays;

/**
 * Whether an address somebody typed may be read at all: https on its usual port, and a host
 * that is out on the internet.
 *
 * <p>An address gets passed around, and the one pasted here must not be a way to have a
 * player's game call their router or a service on their own machine. So every address the
 * host resolves to has to be a public one, and a redirect is checked again like a new
 * address.
 *
 * <p>What is left is a name that resolves to something else between this check and the
 * connection. Java keeps an answer for thirty seconds by default, so both read the same one.
 */
final class PublicAddress {
    /** Turns a host into its addresses; an interface so the tests need no DNS. */
    interface Resolver {
        InetAddress[] resolve(String host) throws UnknownHostException;
    }

    private PublicAddress() {
    }

    /**
     * @throws UnknownHostException when the host does not exist, or there is no network
     */
    static boolean allows(URI address, Resolver resolver) throws UnknownHostException {
        if (!"https".equalsIgnoreCase(address.getScheme()) || address.getHost() == null
                || address.getRawUserInfo() != null
                || (address.getPort() != -1 && address.getPort() != 443)) {
            return false;
        }
        InetAddress[] found = resolver.resolve(address.getHost());
        return found.length > 0 && Arrays.stream(found).allMatch(PublicAddress::isPublic);
    }

    static boolean isPublic(InetAddress address) {
        byte[] bytes = address.getAddress();
        if (address instanceof Inet4Address) {
            return isPublicV4(bytes, 0);
        }
        if (isNat64(bytes)) {
            // 64:ff9b::/96, how a network that is IPv6 only writes an IPv4 address.
            return isPublicV4(bytes, 12);
        }
        // 2000::/3 is all that is handed out to the internet. The two tunnels in it, 2002::/16
        // and 2001::/32, carry an IPv4 address of their own that this would not see.
        int first = pair(bytes, 0);
        return (first & 0xE000) == 0x2000 && first != 0x2002 && !(first == 0x2001 && pair(bytes, 2) == 0);
    }

    private static boolean isNat64(byte[] bytes) {
        if (pair(bytes, 0) != 0x0064 || pair(bytes, 2) != 0xFF9B) {
            return false;
        }
        for (int index = 4; index < 12; index++) {
            if (bytes[index] != 0) {
                return false;
            }
        }
        return true;
    }

    private static boolean isPublicV4(byte[] bytes, int at) {
        int first = bytes[at] & 0xFF;
        int second = bytes[at + 1] & 0xFF;
        int third = bytes[at + 2] & 0xFF;
        return switch (first) {
            // "This" network, private, loopback.
            case 0, 10, 127 -> false;
            // Shared by an operator's customers.
            case 100 -> second < 64 || second > 127;
            // Link local.
            case 169 -> second != 254;
            case 172 -> second < 16 || second > 31;
            // Private, and the block kept for protocols.
            case 192 -> second != 168 && !(second == 0 && third == 0);
            // Kept for benchmarks.
            case 198 -> second != 18 && second != 19;
            // Multicast and reserved, broadcast included.
            default -> first < 224;
        };
    }

    private static int pair(byte[] bytes, int at) {
        return (bytes[at] & 0xFF) << 8 | bytes[at + 1] & 0xFF;
    }
}

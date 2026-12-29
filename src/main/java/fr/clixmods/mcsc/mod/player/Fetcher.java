/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.player;

import java.io.IOException;
import java.net.URI;

/** One GET request, as an interface so the tests answer in the place of the network. */
interface Fetcher {
    /**
     * @param body     what came back, whatever the status
     * @param location where a redirect points, or null
     */
    record Response(int status, byte[] body, String location) {
    }

    /**
     * Asks once and follows nothing. Blocks, so never on the client thread.
     *
     * @param maxBytes the largest body wanted. Reading stops one byte past it, so a body
     *                 longer than {@code maxBytes} is one that was too heavy
     * @throws IOException when nothing answered, or not in time
     */
    Response get(URI address, int maxBytes) throws IOException;
}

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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.Flow;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;

/** How much of an answer is read, which is what keeps an address from filling the memory. */
class HttpFetcherTest {
    private final AtomicBoolean hungUp = new AtomicBoolean();

    private HttpFetcher.BoundedBody body(int limit) {
        HttpFetcher.BoundedBody body = new HttpFetcher.BoundedBody(limit);
        body.onSubscribe(new Flow.Subscription() {
            @Override
            public void request(long count) {
            }

            @Override
            public void cancel() {
                HttpFetcherTest.this.hungUp.set(true);
            }
        });
        return body;
    }

    @Test
    void aShortBodyIsReadWhole() {
        HttpFetcher.BoundedBody body = body(8);
        body.onNext(List.of(ByteBuffer.wrap(new byte[] {1, 2}), ByteBuffer.wrap(new byte[] {3})));
        body.onNext(List.of(ByteBuffer.wrap(new byte[] {4})));
        body.onComplete();

        assertArrayEquals(new byte[] {1, 2, 3, 4}, body.getBody().toCompletableFuture().join());
    }

    @Test
    void aBodyThatGoesOnIsHungUpOn() {
        HttpFetcher.BoundedBody body = body(3);
        body.onNext(List.of(ByteBuffer.wrap(new byte[2]), ByteBuffer.wrap(new byte[1000]), ByteBuffer.wrap(new byte[9])));

        assertTrue(this.hungUp.get());
        assertEquals(3, body.getBody().toCompletableFuture().join().length);
    }
}

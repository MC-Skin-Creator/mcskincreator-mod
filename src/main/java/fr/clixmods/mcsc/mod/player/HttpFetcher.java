/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.player;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import fr.clixmods.mcsc.mod.MCSkinCreatorClient;

/**
 * The real one. It carries nothing of the session: no token, no cookie, no header but the
 * mod's name.
 *
 * <p>The deadline is on the whole answer, body included. The request's own timeout stops at
 * the headers, and a server that then sends a byte a minute would hold the thread for good.
 */
final class HttpFetcher implements Fetcher {
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final long ANSWER_SECONDS = 8;

    private HttpClient http;

    @Override
    public Response get(URI address, int maxBytes) throws IOException {
        HttpRequest request = HttpRequest.newBuilder(address)
                .header("User-Agent", "mcskincreator-mod/" + MCSkinCreatorClient.version())
                .GET()
                .build();
        CompletableFuture<HttpResponse<byte[]>> answer =
                client().sendAsync(request, headers -> new BoundedBody(maxBytes + 1));
        try {
            HttpResponse<byte[]> response = answer.get(ANSWER_SECONDS, TimeUnit.SECONDS);
            return new Response(response.statusCode(), response.body(),
                    response.headers().firstValue("Location").orElse(null));
        } catch (TimeoutException late) {
            answer.cancel(true);
            throw new IOException("no answer within " + ANSWER_SECONDS + " s", late);
        } catch (ExecutionException failed) {
            throw new IOException(failed.getCause());
        } catch (InterruptedException interrupted) {
            answer.cancel(true);
            Thread.currentThread().interrupt();
            throw new InterruptedIOException();
        }
    }

    private synchronized HttpClient client() {
        if (this.http == null) {
            this.http = HttpClient.newBuilder()
                    .connectTimeout(CONNECT_TIMEOUT)
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .build();
        }
        return this.http;
    }

    /** Keeps the first {@code limit} bytes and hangs up on the rest. */
    static final class BoundedBody implements HttpResponse.BodySubscriber<byte[]> {
        private final int limit;
        private final ByteArrayOutputStream kept = new ByteArrayOutputStream();
        private final CompletableFuture<byte[]> body = new CompletableFuture<>();
        private Flow.Subscription subscription;

        BoundedBody(int limit) {
            this.limit = limit;
        }

        @Override
        public CompletionStage<byte[]> getBody() {
            return this.body;
        }

        @Override
        public void onSubscribe(Flow.Subscription started) {
            this.subscription = started;
            started.request(1);
        }

        @Override
        public void onNext(List<ByteBuffer> buffers) {
            for (ByteBuffer buffer : buffers) {
                byte[] chunk = new byte[Math.min(buffer.remaining(), this.limit - this.kept.size())];
                buffer.get(chunk);
                this.kept.writeBytes(chunk);
            }
            if (this.kept.size() >= this.limit) {
                this.subscription.cancel();
                this.body.complete(this.kept.toByteArray());
            } else {
                this.subscription.request(1);
            }
        }

        @Override
        public void onError(Throwable failure) {
            this.body.completeExceptionally(failure);
        }

        @Override
        public void onComplete() {
            this.body.complete(this.kept.toByteArray());
        }
    }
}

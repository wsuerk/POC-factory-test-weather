package dev.weather.averages.it;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * A local stand-in for Open-Meteo's {@code GET /v1/forecast}. It records each request's decoded query parameters and
 * answers with the body the test sets, optionally holding the answer back until {@link #releaseHeldAnswers()}.
 */
public final class OpenMeteoStub {

    private static final long MAX_HOLD_SECONDS = 30;

    private final HttpServer server;
    private final List<Map<String, String>> requests = new CopyOnWriteArrayList<>();
    private volatile String body = "{}";
    private volatile boolean holdAnswers;
    private volatile CountDownLatch release = new CountDownLatch(1);

    private OpenMeteoStub(HttpServer server) {
        this.server = server;
    }

    /** Starts a stub on a free loopback port. */
    public static OpenMeteoStub start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            OpenMeteoStub stub = new OpenMeteoStub(server);
            server.createContext("/v1/forecast", stub::handle);
            server.setExecutor(Executors.newCachedThreadPool(runnable -> {
                Thread thread = new Thread(runnable, "open-meteo-stub");
                thread.setDaemon(true);
                return thread;
            }));
            server.start();
            return stub;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    /** Forgets recorded requests and goes back to answering {@code {}} at once. */
    public void reset() {
        releaseHeldAnswers();
        requests.clear();
        body = "{}";
        holdAnswers = false;
        release = new CountDownLatch(1);
    }

    public void respondWith(String json) {
        this.body = json;
    }

    /** Holds every answer back until {@link #releaseHeldAnswers()} (or {@value #MAX_HOLD_SECONDS} seconds). */
    public void holdAnswers() {
        this.holdAnswers = true;
    }

    public void releaseHeldAnswers() {
        release.countDown();
    }

    public List<Map<String, String>> requests() {
        return List.copyOf(requests);
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            requests.add(decodeQuery(exchange.getRequestURI().getRawQuery()));
            if (holdAnswers) {
                awaitRelease(release);
            }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        } catch (IOException e) {
            // The caller gave up (for example after its timeout); nothing to answer.
        }
    }

    private static void awaitRelease(CountDownLatch latch) {
        try {
            latch.await(MAX_HOLD_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static Map<String, String> decodeQuery(String rawQuery) {
        Map<String, String> params = new LinkedHashMap<>();
        if (rawQuery == null || rawQuery.isEmpty()) {
            return params;
        }
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            String name = eq < 0 ? pair : pair.substring(0, eq);
            String value = eq < 0 ? "" : pair.substring(eq + 1);
            params.put(URLDecoder.decode(name, StandardCharsets.UTF_8), URLDecoder.decode(value, StandardCharsets.UTF_8));
        }
        return params;
    }
}

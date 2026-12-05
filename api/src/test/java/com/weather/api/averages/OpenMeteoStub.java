package com.weather.api.averages;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

/**
 * A loopback stand-in for the Open-Meteo geocoding and forecast services. It answers {@code /v1/search} and
 * {@code /v1/forecast} with whatever a test sets up, and records every request it receives.
 */
final class OpenMeteoStub {

  /** One request the stub received: its path and its decoded query parameters. */
  record Request(String path, Map<String, List<String>> params) {

    /** The single value of a query parameter, or null if it was not sent. */
    String param(String name) {
      List<String> values = params.get(name);
      if (values == null || values.isEmpty()) {
        return null;
      }
      return values.get(0);
    }

    boolean has(String name) {
      return params.containsKey(name);
    }
  }

  /** A canned answer: an HTTP status and a body. */
  record Reply(int status, String body) {
  }

  static final String GEOCODING_PATH = "/v1/search";
  static final String FORECAST_PATH = "/v1/forecast";

  private final HttpServer server;
  private final List<Request> requests = new CopyOnWriteArrayList<>();
  private volatile Reply geocodingReply;
  private volatile Reply forecastReply;

  private OpenMeteoStub(HttpServer server) {
    this.server = server;
    reset();
  }

  static OpenMeteoStub start() {
    try {
      HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
      OpenMeteoStub stub = new OpenMeteoStub(server);
      server.createContext("/", stub::handle);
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

  String baseUrl() {
    return "http://127.0.0.1:" + server.getAddress().getPort();
  }

  /** Forgets recorded requests and makes both services answer 500 until a test sets them up. */
  void reset() {
    requests.clear();
    geocodingReply = new Reply(500, "{\"error\":true,\"reason\":\"not set up\"}");
    forecastReply = new Reply(500, "{\"error\":true,\"reason\":\"not set up\"}");
  }

  void geocodingReplies(int status, String body) {
    geocodingReply = new Reply(status, body);
  }

  void forecastReplies(int status, String body) {
    forecastReply = new Reply(status, body);
  }

  List<Request> requests() {
    return List.copyOf(requests);
  }

  List<Request> geocodingRequests() {
    return requests.stream().filter(r -> GEOCODING_PATH.equals(r.path())).toList();
  }

  List<Request> forecastRequests() {
    return requests.stream().filter(r -> FORECAST_PATH.equals(r.path())).toList();
  }

  private void handle(HttpExchange exchange) throws IOException {
    String path = exchange.getRequestURI().getRawPath();
    requests.add(new Request(path, parse(exchange.getRequestURI().getRawQuery())));
    Reply reply;
    if (GEOCODING_PATH.equals(path)) {
      reply = geocodingReply;
    } else if (FORECAST_PATH.equals(path)) {
      reply = forecastReply;
    } else {
      reply = new Reply(404, "{\"error\":true,\"reason\":\"unknown path\"}");
    }
    byte[] body = reply.body().getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
    exchange.sendResponseHeaders(reply.status(), body.length == 0 ? -1 : body.length);
    try (OutputStream out = exchange.getResponseBody()) {
      out.write(body);
    }
  }

  private static Map<String, List<String>> parse(String rawQuery) {
    Map<String, List<String>> params = new LinkedHashMap<>();
    if (rawQuery == null || rawQuery.isEmpty()) {
      return params;
    }
    for (String pair : rawQuery.split("&")) {
      if (pair.isEmpty()) {
        continue;
      }
      int eq = pair.indexOf('=');
      String name = decode(eq < 0 ? pair : pair.substring(0, eq));
      String value = eq < 0 ? "" : decode(pair.substring(eq + 1));
      params.computeIfAbsent(name, k -> new ArrayList<>()).add(value);
    }
    return params;
  }

  private static String decode(String text) {
    return URLDecoder.decode(text, StandardCharsets.UTF_8);
  }
}

package dev.weather.api.averages;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/** A stand-in for the Open-Meteo forecast service, served on a free local port. */
final class OpenMeteoStub {

  /** One request the stub received: its path and its decoded query parameters. */
  record Received(String path, Map<String, String> params) {
  }

  private final HttpServer server;
  private final List<Received> received = new CopyOnWriteArrayList<>();
  private volatile int status = 200;
  private volatile String body = "{}";
  private volatile CountDownLatch hold;

  private OpenMeteoStub(HttpServer server) {
    this.server = server;
  }

  /** Starts a stub on a free port of the loopback interface. */
  static OpenMeteoStub start() {
    try {
      HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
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

  /** Forgets earlier requests, answers 200 with an empty object, and stops holding requests. */
  void reset() {
    received.clear();
    status = 200;
    body = "{}";
    CountDownLatch latch = hold;
    hold = null;
    if (latch != null) {
      latch.countDown();
    }
  }

  void respond(int newStatus, String newBody) {
    status = newStatus;
    body = newBody;
  }

  /** Makes the stub hold every request without answering until the next reset. */
  void hang() {
    hold = new CountDownLatch(1);
  }

  List<Received> received() {
    return List.copyOf(received);
  }

  /** Builds an Open-Meteo daily body; a null reading is written as JSON null. */
  static String daily(List<String> dates, List<Double> temperature, List<Double> rainfall,
      List<Double> wind, List<Double> humidity) {
    return "{\"latitude\":40.75,\"longitude\":-74.0,\"daily_units\":{},\"daily\":{"
        + "\"time\":" + dates.stream().map(d -> "\"" + d + "\"")
            .collect(Collectors.joining(",", "[", "]"))
        + ",\"temperature_2m_mean\":" + numbers(temperature)
        + ",\"precipitation_sum\":" + numbers(rainfall)
        + ",\"wind_speed_10m_mean\":" + numbers(wind)
        + ",\"relative_humidity_2m_mean\":" + numbers(humidity)
        + "}}";
  }

  private static String numbers(List<Double> values) {
    return values.stream().map(String::valueOf).collect(Collectors.joining(",", "[", "]"));
  }

  private void handle(HttpExchange exchange) throws IOException {
    received.add(new Received(exchange.getRequestURI().getPath(),
        parse(exchange.getRequestURI().getRawQuery())));
    CountDownLatch latch = hold;
    if (latch != null) {
      try {
        latch.await(30, TimeUnit.SECONDS);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }
    byte[] bytes = body.getBytes(UTF_8);
    exchange.getResponseHeaders().set("Content-Type", "application/json");
    exchange.sendResponseHeaders(status, bytes.length);
    try (OutputStream out = exchange.getResponseBody()) {
      out.write(bytes);
    }
  }

  private static Map<String, String> parse(String rawQuery) {
    Map<String, String> params = new LinkedHashMap<>();
    if (rawQuery == null || rawQuery.isEmpty()) {
      return params;
    }
    for (String pair : rawQuery.split("&")) {
      int equals = pair.indexOf('=');
      String name = equals < 0 ? pair : pair.substring(0, equals);
      String value = equals < 0 ? "" : pair.substring(equals + 1);
      params.put(URLDecoder.decode(name, UTF_8), URLDecoder.decode(value, UTF_8));
    }
    return params;
  }
}

package com.example.weather.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.function.Function;

/**
 * A local HTTP server standing in for one Open-Meteo service. It answers every path under its base URL, records each
 * request it receives and answers with whatever the current responder returns. No test talks to the real Open-Meteo.
 */
final class OpenMeteoStub {

	/** A request the stub received. */
	record RecordedRequest(String method, String path, Map<String, List<String>> query) {

		/** The first value of a query parameter, or {@code null} if it wasn't sent. */
		String param(String name) {
			List<String> values = query.get(name);
			return values == null || values.isEmpty() ? null : values.get(0);
		}

		/** All values of a comma-separated (or repeated) query parameter, flattened. */
		List<String> listParam(String name) {
			List<String> values = query.get(name);
			if (values == null) {
				return List.of();
			}
			List<String> result = new ArrayList<>();
			for (String value : values) {
				for (String part : value.split(",")) {
					String trimmed = part.trim();
					if (!trimmed.isEmpty()) {
						result.add(trimmed);
					}
				}
			}
			return result;
		}
	}

	/** What the stub answers with. */
	record StubResponse(int status, String body) {
	}

	private final HttpServer server;
	private final List<RecordedRequest> requests = new CopyOnWriteArrayList<>();
	private volatile Function<RecordedRequest, StubResponse> responder;

	private OpenMeteoStub(HttpServer server) {
		this.server = server;
		reset();
	}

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

	/** A base URL on a free local port that is closed again at once, so connections to it are refused. */
	static String closedPortBaseUrl() {
		try (ServerSocket socket = new ServerSocket()) {
			socket.bind(new InetSocketAddress("127.0.0.1", 0));
			return "http://127.0.0.1:" + socket.getLocalPort();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	String baseUrl() {
		return "http://127.0.0.1:" + server.getAddress().getPort();
	}

	/** Forgets recorded requests and answers {@code 500} until told otherwise. */
	void reset() {
		requests.clear();
		responder = request -> new StubResponse(500, "{\"error\":true,\"reason\":\"stub not configured\"}");
	}

	void respondWith(int status, String body) {
		responder = request -> new StubResponse(status, body);
	}

	void respondWith(Function<RecordedRequest, StubResponse> newResponder) {
		responder = newResponder;
	}

	List<RecordedRequest> requests() {
		return Collections.unmodifiableList(new ArrayList<>(requests));
	}

	private void handle(HttpExchange exchange) throws IOException {
		try (InputStream ignored = exchange.getRequestBody()) {
			ignored.readAllBytes();
		}
		URI uri = exchange.getRequestURI();
		RecordedRequest request = new RecordedRequest(exchange.getRequestMethod(), uri.getPath(), parseQuery(uri.getRawQuery()));
		requests.add(request);
		StubResponse response;
		try {
			response = responder.apply(request);
		} catch (RuntimeException e) {
			response = new StubResponse(500, "{\"error\":true,\"reason\":\"stub failure\"}");
		}
		byte[] bytes = response.body() == null ? new byte[0] : response.body().getBytes(StandardCharsets.UTF_8);
		exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
		exchange.sendResponseHeaders(response.status(), bytes.length == 0 ? -1 : bytes.length);
		if (bytes.length > 0) {
			try (OutputStream out = exchange.getResponseBody()) {
				out.write(bytes);
			}
		}
		exchange.close();
	}

	private static Map<String, List<String>> parseQuery(String rawQuery) {
		Map<String, List<String>> query = new LinkedHashMap<>();
		if (rawQuery == null || rawQuery.isEmpty()) {
			return query;
		}
		for (String pair : rawQuery.split("&")) {
			if (pair.isEmpty()) {
				continue;
			}
			int eq = pair.indexOf('=');
			String key = eq < 0 ? pair : pair.substring(0, eq);
			String value = eq < 0 ? "" : pair.substring(eq + 1);
			query.computeIfAbsent(decode(key), k -> new ArrayList<>()).add(decode(value));
		}
		return query;
	}

	private static String decode(String value) {
		return URLDecoder.decode(value, StandardCharsets.UTF_8);
	}

	@Override
	public String toString() {
		return "OpenMeteoStub" + Arrays.toString(requests.toArray());
	}
}

package com.weather.api.averages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Calls {@code GET /averages} through MockMvc and checks its answers against the spec. */
final class AveragesCalls {

  static final String ZIP_PROBLEM = "Zip code is invalid: it must be a five-digit US zip code.";
  static final String DAYS_PROBLEM = "Days is required and must be a whole number from 1 to 30.";
  static final String UNITS_PROBLEM = "Units must be 'imperial' or 'metric'.";
  static final String NO_DATA = "No data found for this location.";
  static final String UNAVAILABLE = "Service unavailable.";
  static final String ATTRIBUTION = "Weather data by Open-Meteo.com (https://open-meteo.com/), "
      + "licensed under CC BY 4.0 (https://creativecommons.org/licenses/by/4.0/).";

  static final String DEGREES_F = "°F";
  static final String DEGREES_C = "°C";

  private static final Pattern ATTRIBUTION_LAST =
      Pattern.compile("\"attribution\"\\s*:\\s*\"(?:[^\"\\\\]|\\\\.)*\"\\s*}\\s*$");

  private AveragesCalls() {
  }

  /** An answer from the endpoint. */
  record Response(int status, String contentType, String body) {

    Object read(String path) {
      return JsonPath.read(body, path);
    }

    Map<?, ?> root() {
      Object root = read("$");
      assertInstanceOf(Map.class, root, "the body is a JSON object: " + body);
      return (Map<?, ?>) root;
    }
  }

  /** Calls the endpoint, leaving out any parameter given as null. */
  static Response call(MockMvc mockMvc, String zip, String days, String units) {
    MockHttpServletRequestBuilder request = get("/averages");
    if (zip != null) {
      request.param("zip", zip);
    }
    if (days != null) {
      request.param("days", days);
    }
    if (units != null) {
      request.param("units", units);
    }
    try {
      MockHttpServletResponse response = mockMvc.perform(request).andReturn().getResponse();
      return new Response(response.getStatus(), response.getContentType(),
          response.getContentAsString(StandardCharsets.UTF_8));
    } catch (Exception e) {
      throw new AssertionError("GET /averages failed", e);
    }
  }

  static void assertJson(Response response) {
    assertNotNull(response.contentType(), "the response has a content type");
    assertTrue(MediaType.parseMediaType(response.contentType()).isCompatibleWith(MediaType.APPLICATION_JSON),
        "the response is JSON but was " + response.contentType());
  }

  /** A 200 with the given zip code, units and period, and the attribution as the last member. */
  static void assertOk(Response response, String zipCode, String units, String startDate, String endDate) {
    assertEquals(200, response.status(), response.body());
    assertJson(response);
    assertEquals(zipCode, response.read("$.zipCode"));
    assertEquals(units, response.read("$.units"));
    assertEquals(startDate, response.read("$.startDate"));
    assertEquals(endDate, response.read("$.endDate"));
    assertAttributionLast(response);
  }

  static void assertAttributionLast(Response response) {
    assertEquals(ATTRIBUTION, response.read("$.attribution"));
    Matcher matcher = ATTRIBUTION_LAST.matcher(response.body());
    assertTrue(matcher.find(), "attribution is the last member of the body: " + response.body());
  }

  /** One average: its value, rounded to one decimal place, and its unit label. */
  static void assertAverage(Response response, String metric, double value, String unit) {
    Object actual = response.read("$.averages." + metric + ".value");
    assertInstanceOf(Number.class, actual, metric + " value is a JSON number: " + response.body());
    assertEquals(value, ((Number) actual).doubleValue(), 1e-9, metric + " value: " + response.body());
    assertEquals(unit, response.read("$.averages." + metric + ".unit"), metric + " unit");
  }

  /** An average whose value is present as JSON null. */
  static void assertNullAverage(Response response, String metric, String unit) {
    Object member = response.read("$.averages." + metric);
    assertInstanceOf(Map.class, member, metric + " is a JSON object: " + response.body());
    Map<?, ?> average = (Map<?, ?>) member;
    assertTrue(average.containsKey("value"), metric + " has a value member: " + response.body());
    assertNull(average.get("value"), metric + " value is null: " + response.body());
    assertEquals(unit, average.get("unit"), metric + " unit");
  }

  static void assertMessages(Response response, String... expected) {
    Object messages = response.read("$.messages");
    assertInstanceOf(List.class, messages, "messages is an array: " + response.body());
    assertEquals(List.of(expected), messages, "messages: " + response.body());
  }

  /** A 400 whose problems are exactly these, in this order, and whose message joins them with a space. */
  static void assertBadRequest(Response response, String... problems) {
    assertEquals(400, response.status(), response.body());
    assertJson(response);
    assertEquals(List.of(problems), response.read("$.problems"), "problems: " + response.body());
    assertEquals(String.join(" ", problems), response.read("$.message"), "message: " + response.body());
  }

  /** A 404 with the no-data message and no averages. */
  static void assertNoData(Response response) {
    assertEquals(404, response.status(), response.body());
    assertJson(response);
    assertEquals(NO_DATA, response.read("$.message"), "message: " + response.body());
    assertFalse(response.root().containsKey("averages"), "a 404 has no averages: " + response.body());
  }

  /** A 503 with the service-unavailable message and no averages. */
  static void assertServiceUnavailable(Response response) {
    assertEquals(503, response.status(), response.body());
    assertJson(response);
    assertEquals(UNAVAILABLE, response.read("$.message"), "message: " + response.body());
    assertFalse(response.root().containsKey("averages"), "a 503 has no averages: " + response.body());
  }

  /** The member names appear in the body in the given order. */
  static void assertInOrder(String body, String... members) {
    int previous = -1;
    for (String member : members) {
      int at = body.indexOf("\"" + member + "\"");
      assertTrue(at >= 0, member + " is in the body: " + body);
      assertTrue(at > previous, member + " comes after the member before it: " + body);
      previous = at;
    }
  }
}

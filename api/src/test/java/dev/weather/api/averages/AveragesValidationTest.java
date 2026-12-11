package dev.weather.api.averages;

import static org.assertj.core.api.Assertions.assertThat;

import dev.weather.api.averages.AveragesApi.Reply;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(FixedClockConfig.class)
class AveragesValidationTest {

  static final OpenMeteoStub STUB = OpenMeteoStub.start();

  @Value("${local.server.port}")
  int port;

  @DynamicPropertySource
  static void openMeteo(DynamicPropertyRegistry registry) {
    registry.add("weather.open-meteo.base-url", STUB::baseUrl);
  }

  @BeforeEach
  void resetStub() {
    STUB.reset();
  }

  /** Asserts a 400 invalid-input answer and returns its field messages by field name. */
  private static Map<String, String> fieldErrors(Reply reply, String query) {
    assertThat(reply.status()).as("status for %s", query).isEqualTo(400);
    JsonNode body = reply.json();
    assertThat(body.path("error").asString()).as("error for %s", query)
        .isEqualTo("invalid-input");
    assertThat(body.path("message").asString("")).as("message for %s", query).isNotBlank();
    assertThat(body.has("averages")).as("averages key for %s", query).isFalse();
    JsonNode entries = body.path("fieldErrors");
    assertThat(entries.isArray()).as("fieldErrors is an array for %s", query).isTrue();
    List<String> fields = new ArrayList<>();
    Map<String, String> messages = new HashMap<>();
    for (JsonNode entry : entries) {
      fields.add(entry.path("field").asString(""));
      messages.put(entry.path("field").asString(""), entry.path("message").asString(""));
    }
    assertThat(fields).as("fields for %s", query).doesNotHaveDuplicates();
    return messages;
  }

  private static void assertPlainWords(String message) {
    assertThat(message).isNotBlank();
    assertThat(message).doesNotContainIgnoringCase("exception");
    assertThat(message).doesNotContain("java.", "dev.weather", "\tat ");
  }

  @Test
  void rejectsAnUnknownZipTooManyDaysAndKelvinUnitsInOneError() {
    String query = "zip=00000&days=45&units=kelvin";

    Reply reply = AveragesApi.get(port, query);

    Map<String, String> messages = fieldErrors(reply, query);
    assertThat(messages).containsOnlyKeys("zip", "days", "units");
    messages.values().forEach(AveragesValidationTest::assertPlainWords);
    assertThat(messages.get("days")).contains("1", "30");
    assertThat(messages.get("units")).contains("imperial", "metric");
    assertThat(STUB.received()).isEmpty();
  }

  @Test
  void rejectsZipsThatAreNotKnownUsZipCodes() {
    List<String> queries = List.of("zip=ABCDE&days=7", "zip=1234&days=7", "zip=00000&days=7",
        "zip=99999&days=7", "zip=123456&days=7", "days=7");
    for (String query : queries) {
      Map<String, String> messages = fieldErrors(AveragesApi.get(port, query), query);

      assertThat(messages).as("fields for %s", query).containsOnlyKeys("zip");
      assertPlainWords(messages.get("zip"));
    }
    assertThat(STUB.received()).isEmpty();
  }

  @Test
  void rejectsDayCountsThatAreNotWholeNumbersFromOneToThirty() {
    List<String> queries = List.of("zip=10001&days=abc", "zip=10001&days=7.5",
        "zip=10001&days=0", "zip=10001&days=31", "zip=10001&days=45", "zip=10001&days=-3",
        "zip=10001");
    for (String query : queries) {
      Map<String, String> messages = fieldErrors(AveragesApi.get(port, query), query);

      assertThat(messages).as("fields for %s", query).containsOnlyKeys("days");
      assertPlainWords(messages.get("days"));
      assertThat(messages.get("days")).as("days message for %s", query).contains("1", "30");
    }
    assertThat(STUB.received()).isEmpty();
  }

  @Test
  void rejectsUnitsOtherThanImperialOrMetric() {
    for (String units : List.of("kelvin", "celsius", "si")) {
      String query = "zip=10001&days=7&units=" + units;

      Map<String, String> messages = fieldErrors(AveragesApi.get(port, query), query);

      assertThat(messages).as("fields for %s", query).containsOnlyKeys("units");
      assertPlainWords(messages.get("units"));
      assertThat(messages.get("units")).contains("imperial", "metric");
    }
    assertThat(STUB.received()).isEmpty();
  }

  @Test
  void namesOnlyTheInvalidFieldsWhenSomeInputsAreValid() {
    String query = "zip=ABCDE&days=7&units=kelvin";

    Map<String, String> messages = fieldErrors(AveragesApi.get(port, query), query);

    assertThat(messages).containsOnlyKeys("zip", "units");
    assertThat(STUB.received()).isEmpty();
  }

  @Test
  void rejectsMissingZipAndDayCountTogether() {
    Map<String, String> messages = fieldErrors(AveragesApi.get(port, "units=metric"), "units");

    assertThat(messages).containsOnlyKeys("zip", "days");
    assertThat(STUB.received()).isEmpty();
  }
}

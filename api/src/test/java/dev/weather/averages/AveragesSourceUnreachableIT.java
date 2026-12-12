package dev.weather.averages;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** {@code GET /averages} when nothing listens at the configured Open-Meteo address. */
@SpringBootTest
@AutoConfigureMockMvc
class AveragesSourceUnreachableIT {

    private static final String UNREACHABLE_BASE_URL = "http://127.0.0.1:" + closedPort();

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void openMeteo(DynamicPropertyRegistry registry) {
        registry.add("open-meteo.base-url", () -> UNREACHABLE_BASE_URL);
        registry.add("open-meteo.timeout", () -> "1s");
    }

    @Test
    void reportsTheWeatherSourceUnavailableWhenItCannotBeReached() throws Exception {
        mockMvc.perform(get("/averages").param("zip", "10001").param("days", "7"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Weather source unavailable"))
                .andExpect(jsonPath("$.detail").value("Weather data can't be fetched right now. Please try again later."))
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.averages").doesNotExist())
                .andExpect(jsonPath("$.startDate").doesNotExist())
                .andExpect(jsonPath("$.attribution").doesNotExist());
    }

    private static int closedPort() {
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

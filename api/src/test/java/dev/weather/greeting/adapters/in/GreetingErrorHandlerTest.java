package dev.weather.greeting.adapters.in;

import static org.assertj.core.api.Assertions.assertThat;

import dev.weather.greeting.domain.InvalidNameException;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;

class GreetingErrorHandlerTest {

    @Test
    void mapsAnInvalidNameToBadRequest() {
        ProblemDetail problem = new GreetingErrorHandler().invalidName(new InvalidNameException("bad name"));

        assertThat(problem.getStatus()).isEqualTo(400);
        assertThat(problem.getDetail()).isEqualTo("bad name");
    }
}

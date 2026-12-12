package dev.weather.averages.adapters.out;

import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wiring for the averages feature: its settings and the clock it reads the time from. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(OpenMeteoProperties.class)
public class AveragesConfiguration {

    @Bean
    public Clock averagesClock() {
        return Clock.systemUTC();
    }
}

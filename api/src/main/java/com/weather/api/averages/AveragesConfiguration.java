package com.weather.api.averages;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Beans for the averages feature. */
@Configuration
public class AveragesConfiguration {

  /** The only source of "now". */
  @Bean
  public Clock clock() {
    return Clock.systemUTC();
  }
}

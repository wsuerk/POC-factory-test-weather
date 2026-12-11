package dev.weather.api.hello;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Answers a hello-world greeting, the skeleton's only endpoint. */
@RestController
public class HelloController {

  static final String GREETING = "Hello from Weather";

  /**
   * Returns the greeting.
   *
   * @return the greeting text
   */
  @GetMapping("/hello")
  public String hello() {
    return GREETING;
  }
}

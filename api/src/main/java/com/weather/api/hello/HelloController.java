package com.weather.api.hello;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Says hello, to show the API is up. */
@RestController
public class HelloController {

  static final String GREETING = "Hello, Weather";

  @GetMapping("/hello")
  public String hello() {
    return GREETING;
  }
}

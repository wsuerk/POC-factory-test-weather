package com.weather.api.averages;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** A fixed UTC clock whose instant each test can set, so one shared application context serves every test. */
final class SettableClock extends Clock {

  private volatile Instant instant;

  SettableClock(Instant instant) {
    this.instant = instant;
  }

  void set(Instant newInstant) {
    this.instant = newInstant;
  }

  @Override
  public ZoneId getZone() {
    return ZoneOffset.UTC;
  }

  @Override
  public Clock withZone(ZoneId zone) {
    return Clock.fixed(instant, zone);
  }

  @Override
  public Instant instant() {
    return instant;
  }
}

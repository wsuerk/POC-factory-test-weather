package com.weather.api.averages;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A validated averages request: a five-digit zip code, a day count from 1 to 30 and the units. */
record AveragesRequest(String zipCode, int days, Units units) {

  static final String ZIP_PROBLEM = "Zip code is invalid: it must be a five-digit US zip code.";
  static final String DAYS_PROBLEM = "Days is required and must be a whole number from 1 to 30.";
  static final String UNITS_PROBLEM = "Units must be 'imperial' or 'metric'.";

  static final int MIN_DAYS = 1;
  static final int MAX_DAYS = 30;

  private static final Pattern ZIP = Pattern.compile("([0-9]{5})(?:-[0-9]{4})?");
  private static final Pattern DAYS = Pattern.compile("[0-9]{1,9}");

  /** Thrown when one or more parameters are invalid; holds one problem per invalid parameter. */
  static final class InvalidException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient List<String> problems;

    InvalidException(List<String> problems) {
      super(String.join(" ", problems));
      this.problems = List.copyOf(problems);
    }

    List<String> problems() {
      return problems;
    }
  }

  /** Validates the raw parameters, reporting every invalid one in the order zip, days, units. */
  static AveragesRequest parse(String zip, String days, String units) {
    List<String> problems = new ArrayList<>();
    String zipCode = parseZip(zip);
    if (zipCode == null) {
      problems.add(ZIP_PROBLEM);
    }
    int dayCount = parseDays(days);
    if (dayCount < MIN_DAYS) {
      problems.add(DAYS_PROBLEM);
    }
    Units chosen = parseUnits(units);
    if (chosen == null) {
      problems.add(UNITS_PROBLEM);
    }
    if (!problems.isEmpty()) {
      throw new InvalidException(problems);
    }
    return new AveragesRequest(zipCode, dayCount, chosen);
  }

  private static String parseZip(String zip) {
    if (zip == null) {
      return null;
    }
    Matcher matcher = ZIP.matcher(zip.strip());
    return matcher.matches() ? matcher.group(1) : null;
  }

  /** The day count, or 0 if it is missing or invalid. */
  private static int parseDays(String days) {
    if (days == null || !DAYS.matcher(days).matches()) {
      return 0;
    }
    int value = Integer.parseInt(days);
    return value >= MIN_DAYS && value <= MAX_DAYS ? value : 0;
  }

  private static Units parseUnits(String units) {
    if (units == null) {
      return Units.IMPERIAL;
    }
    return switch (units.toLowerCase(Locale.ROOT)) {
      case "imperial" -> Units.IMPERIAL;
      case "metric" -> Units.METRIC;
      default -> null;
    };
  }
}

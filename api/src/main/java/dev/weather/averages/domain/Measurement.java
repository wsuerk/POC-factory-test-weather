package dev.weather.averages.domain;

/** The four weather measurements the API averages. */
public enum Measurement {
    TEMPERATURE("Temperature"),
    RAINFALL("Rainfall"),
    WIND("Wind"),
    HUMIDITY("Humidity");

    private final String displayName;

    Measurement(String displayName) {
        this.displayName = displayName;
    }

    /** The measurement's name in plain words, for sentences. */
    public String displayName() {
        return displayName;
    }
}

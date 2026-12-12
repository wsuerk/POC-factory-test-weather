package dev.weather.averages.adapters.in;

import dev.weather.averages.application.GetAveragesUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Thin web adapter: maps {@code GET /averages} to the use case. Every parameter is an optional string, so the domain
 * validates them all together instead of Spring rejecting a missing or unconvertible one.
 */
@RestController
public class AveragesController {

    private final GetAveragesUseCase getAverages;

    public AveragesController(GetAveragesUseCase getAverages) {
        this.getAverages = getAverages;
    }

    @GetMapping("/averages")
    public AveragesResponse averages(
            @RequestParam(required = false) String zip,
            @RequestParam(required = false) String days,
            @RequestParam(required = false) String units) {
        return AveragesResponse.from(getAverages.averages(zip, days, units));
    }
}

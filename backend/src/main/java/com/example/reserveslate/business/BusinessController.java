package com.example.reserveslate.business;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BusinessController {

    private final BusinessSettings settings;

    public BusinessController(BusinessSettings settings) {
        this.settings = settings;
    }

    @GetMapping(path = "/api/business", produces = MediaType.APPLICATION_JSON_VALUE)
    public BusinessSummary getBusiness() {
        return new BusinessSummary(settings.displayName(), settings.timeZone().getId());
    }

    public record BusinessSummary(String displayName, String timeZone) {}
}
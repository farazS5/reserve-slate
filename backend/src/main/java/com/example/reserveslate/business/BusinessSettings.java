package com.example.reserveslate.business;

import java.time.ZoneId;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.Assert;

@ConfigurationProperties("reserve-slate.business")
public record BusinessSettings(String displayName, ZoneId timeZone) {

    public BusinessSettings {
        Assert.hasText(displayName, "Set reserve-slate.business.display-name");
        Assert.notNull(timeZone, "Set reserve-slate.business.time-zone");
        displayName = displayName.strip();
    }
}
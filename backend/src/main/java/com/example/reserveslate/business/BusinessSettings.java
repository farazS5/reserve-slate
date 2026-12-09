package com.example.reserveslate.business;

import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.Assert;

@ConfigurationProperties("reserve-slate.business")
public record BusinessSettings(
        String displayName,
        ZoneId timeZone,
        List<ResourceDefinition> resources,
        List<WeeklyOpening> weeklyHours) {

    public BusinessSettings {
        Assert.hasText(displayName, "Set reserve-slate.business.display-name");
        Assert.notNull(timeZone, "Set reserve-slate.business.time-zone");
        displayName = displayName.strip();
        weeklyHours = weeklyHours == null ? List.of() : List.copyOf(weeklyHours);

        resources = resources == null ? List.of() : List.copyOf(resources);
        var seenKeys = new HashSet<String>();
        for (var resource : resources) {
            if (!seenKeys.add(resource.resourceKey())) {
                throw new IllegalArgumentException(
                        "Duplicate resource key: " + resource.resourceKey());
            }
        }
    }

    public record ResourceDefinition(String resourceKey, String displayName) {
        public ResourceDefinition {
            Assert.hasText(resourceKey, "Each resource needs a resource-key");
            Assert.hasText(displayName, "Each resource needs a display-name");
            resourceKey = resourceKey.strip();
            displayName = displayName.strip();
        }
    }
}
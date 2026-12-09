package com.example.reserveslate.availability;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public record OpeningWindow(Instant opensAt, Instant closesAt) {
    private static final int GRID_MINUTES = 15;

    public OpeningWindow {
        if (!opensAt.isBefore(closesAt)) {
            throw new IllegalArgumentException("Opening must precede closing");
        }
    }

    public List<OffsetDateTime> candidateStarts(
            LocalDate date, ZoneId businessZone, int lengthMinutes) {
        if (lengthMinutes < 30 || lengthMinutes > 120 || lengthMinutes % GRID_MINUTES != 0) {
            throw new IllegalArgumentException("Choose 30 to 120 minutes in 15-minute steps");
        }

        var length = Duration.ofMinutes(lengthMinutes);
        var midnight = date.atStartOfDay();
        var rules = businessZone.getRules();
        var starts = new ArrayList<OffsetDateTime>();

        for (int minute = 0; minute < 24 * 60; minute += GRID_MINUTES) {
            var localStart = midnight.plusMinutes(minute);
            for (var offset : rules.getValidOffsets(localStart)) {
                var candidate = localStart.atOffset(offset);
                var start = candidate.toInstant();
                if (!start.isBefore(opensAt) && !start.plus(length).isAfter(closesAt)) {
                    starts.add(candidate);
                }
            }
        }

        starts.sort(OffsetDateTime.timeLineOrder());
        return List.copyOf(starts);
    }
}
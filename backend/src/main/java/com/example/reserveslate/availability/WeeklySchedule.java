package com.example.reserveslate.availability;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import com.example.reserveslate.business.BusinessSettings;

import static java.time.temporal.TemporalAdjusters.previousOrSame;

public final class WeeklySchedule {
    private WeeklySchedule() {
    }

    public static List<OffsetDateTime> upcomingStarts(
            BusinessSettings business, LocalDate date, int lengthMinutes, Instant now) {
        return candidateStarts(business, date, lengthMinutes).stream()
                .filter(start -> !start.toInstant().isBefore(now))
                .toList();
    }

    public static List<OffsetDateTime> candidateStarts(
            BusinessSettings business, LocalDate date, int lengthMinutes) {
        var zone = business.timeZone();
        var windows = new ArrayList<OpeningWindow>();
        for (var rule : business.weeklyHours()) {
            for (var weekday : rule.days()) {
                // Include hours on either side of midnight when a booking spans two dates.
                var onOrBefore = date.with(previousOrSame(weekday));
                var following = onOrBefore.plusWeeks(1);
                windows.addAll(WeeklyOpeningResolver.resolve(rule, onOrBefore, zone));
                windows.addAll(WeeklyOpeningResolver.resolve(rule, following, zone));
            }
        }
        return OpeningWindow.candidateStartsIn(windows, date, zone, lengthMinutes);
    }
}

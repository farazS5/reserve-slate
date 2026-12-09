package com.example.reserveslate.availability;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import com.example.reserveslate.business.WeeklyOpening;

public final class WeeklyOpeningResolver {
    private WeeklyOpeningResolver() {
    }

    public static List<OpeningWindow> resolve(
            WeeklyOpening rule, LocalDate openingDate, ZoneId zone) {
        if (!rule.days().contains(openingDate.getDayOfWeek())) {
            return List.of();
        }

        var closingDate = rule.closesNextDay() ? openingDate.plusDays(1) : openingDate;
        var localOpen = openingDate.atTime(rule.opensAt());
        var localClose = closingDate.atTime(rule.closesAt());
        var zoneRules = zone.getRules();
        var windows = new ArrayList<OpeningWindow>();

        // Bound every instant that could fall inside the local interval.
        var segmentStart = localOpen.toInstant(ZoneOffset.MAX);
        var limit = localClose.toInstant(ZoneOffset.MIN);

        while (segmentStart.isBefore(limit)) {
            var offset = zoneRules.getOffset(segmentStart);
            var change = zoneRules.nextTransition(segmentStart);
            var segmentEnd = change == null ? limit : earlier(limit, change.getInstant());

            // The offset is constant throughout this segment.
            var opensAt = later(segmentStart, localOpen.toInstant(offset));
            var closesAt = earlier(segmentEnd, localClose.toInstant(offset));

            if (opensAt.isBefore(closesAt)) {
                if (!windows.isEmpty() && windows.getLast().closesAt().equals(opensAt)) {
                    opensAt = windows.removeLast().opensAt();
                }
                windows.add(new OpeningWindow(opensAt, closesAt));
            }
            segmentStart = segmentEnd;
        }

        return List.copyOf(windows);
    }

    private static Instant earlier(Instant first, Instant second) {
        return first.isBefore(second) ? first : second;
    }

    private static Instant later(Instant first, Instant second) {
        return first.isAfter(second) ? first : second;
    }
}
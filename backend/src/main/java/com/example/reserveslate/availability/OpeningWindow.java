package com.example.reserveslate.availability;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public record OpeningWindow(Instant opensAt, Instant closesAt) {
    private static final int GRID_MINUTES = 15;

    public OpeningWindow {
        if (!opensAt.isBefore(closesAt)) {
            throw new IllegalArgumentException("Opening must precede closing");
        }
    }

    private static List<OpeningWindow> merge(List<OpeningWindow> windows) {
        var sorted = windows.stream()
                .sorted(Comparator.comparing(OpeningWindow::opensAt))
                .toList();
        var periods = new ArrayList<OpeningWindow>();
        for (var window : sorted) {
            if (periods.isEmpty() || window.opensAt().isAfter(periods.getLast().closesAt())) {
                periods.add(window);
            } else if (window.closesAt().isAfter(periods.getLast().closesAt())) {
                var previous = periods.removeLast();
                periods.add(new OpeningWindow(previous.opensAt(), window.closesAt()));
            }
        }
        return periods;
    }

    public List<OffsetDateTime> candidateStarts(
            LocalDate date, ZoneId businessZone, int lengthMinutes) {
        return candidateStartsIn(List.of(this), date, businessZone, lengthMinutes);
    }

    static boolean supportsLength(int lengthMinutes) {
        return lengthMinutes >= 30 && lengthMinutes <= 120 && lengthMinutes % GRID_MINUTES == 0;
    }

    static List<OffsetDateTime> candidateStartsIn(
            List<OpeningWindow> windows, LocalDate date, ZoneId businessZone, int lengthMinutes) {
        if (!supportsLength(lengthMinutes)) {
            throw new IllegalArgumentException("Choose 30 to 120 minutes in 15-minute steps");
        }

        if (windows.isEmpty()) {
            return List.of();
        }
        var periods = merge(windows);
        var length = Duration.ofMinutes(lengthMinutes);
        var midnight = date.atStartOfDay();
        var rules = businessZone.getRules();
        var starts = new ArrayList<OffsetDateTime>();

        for (int minute = 0; minute < 24 * 60; minute += GRID_MINUTES) {
            var localStart = midnight.plusMinutes(minute);
            for (var offset : rules.getValidOffsets(localStart)) {
                var candidate = localStart.atOffset(offset);
                var start = candidate.toInstant();
                var end = start.plus(length);
                if (periods.stream().anyMatch(period ->
                        !start.isBefore(period.opensAt()) && !end.isAfter(period.closesAt()))) {
                    starts.add(candidate);
                }
            }
        }

        starts.sort(OffsetDateTime.timeLineOrder());
        return List.copyOf(starts);
    }
}
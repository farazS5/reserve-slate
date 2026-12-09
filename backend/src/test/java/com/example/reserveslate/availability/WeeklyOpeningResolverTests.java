package com.example.reserveslate.availability;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Set;

import com.example.reserveslate.business.WeeklyOpening;
import org.junit.jupiter.api.Test;

import static com.example.reserveslate.availability.WeeklyOpeningResolver.resolve;
import static org.assertj.core.api.Assertions.assertThat;

class WeeklyOpeningResolverTests {

    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");

    @Test
    void coworkingHoursFeedTheExistingCalculator() {
        var monday = LocalDate.of(2025, 1, 6);
        var hours = rule(DayOfWeek.MONDAY, "08:10", "18:00", false);

        var windows = resolve(hours, monday, TORONTO);

        assertThat(windows).containsExactly(
                utc("2025-01-06T13:10:00Z", "2025-01-06T23:00:00Z"));
        assertThat(windows.getFirst().candidateStarts(monday, TORONTO, 45)).hasSize(37);
    }

    @Test
    void rentalHasSaturdayHoursInVancouverAndClosesSunday() {
        var saturday = LocalDate.of(2025, 1, 11);
        var zone = ZoneId.of("America/Vancouver");
        var hours = rule(DayOfWeek.SATURDAY, "10:00", "14:00", false);

        assertThat(resolve(hours, saturday, zone)).containsExactly(
                utc("2025-01-11T18:00:00Z", "2025-01-11T22:00:00Z"));
        assertThat(resolve(hours, saturday.plusDays(1), zone)).isEmpty();
    }

    @Test
    void fridayOvernightOpeningSuppliesSaturdayStarts() {
        var friday = LocalDate.of(2025, 1, 10);
        var hours = rule(DayOfWeek.FRIDAY, "23:45", "00:45", true);

        var windows = resolve(hours, friday, TORONTO);

        assertThat(windows).containsExactly(
                utc("2025-01-11T04:45:00Z", "2025-01-11T05:45:00Z"));
        assertThat(windows.getFirst().candidateStarts(friday.plusDays(1), TORONTO, 30))
                .containsExactly(
                        OffsetDateTime.parse("2025-01-11T00:00-05:00"),
                        OffsetDateTime.parse("2025-01-11T00:15-05:00"));
    }

    @Test
    void springGapCanRemoveAllOrPartOfAnOpening() {
        var sunday = LocalDate.of(2025, 3, 9);
        var skipped = rule(DayOfWeek.SUNDAY, "02:10", "02:40", false);
        var partlySkipped = rule(DayOfWeek.SUNDAY, "02:10", "03:20", false);

        assertThat(resolve(skipped, sunday, TORONTO)).isEmpty();
        assertThat(resolve(partlySkipped, sunday, TORONTO)).containsExactly(
                utc("2025-03-09T07:00:00Z", "2025-03-09T07:20:00Z"));
    }

    @Test
    void openingAcrossTheSpringJumpIsContinuous() {
        var sunday = LocalDate.of(2025, 3, 9);
        var hours = rule(DayOfWeek.SUNDAY, "01:45", "03:15", false);

        assertThat(resolve(hours, sunday, TORONTO)).containsExactly(
                utc("2025-03-09T06:45:00Z", "2025-03-09T07:15:00Z"));
    }

    @Test
    void repeatedLocalHalfHourProducesTwoSeparateWindows() {
        var sunday = LocalDate.of(2025, 11, 2);
        var hours = rule(DayOfWeek.SUNDAY, "01:15", "01:45", false);

        var windows = resolve(hours, sunday, TORONTO);

        assertThat(windows).containsExactly(
                utc("2025-11-02T05:15:00Z", "2025-11-02T05:45:00Z"),
                utc("2025-11-02T06:15:00Z", "2025-11-02T06:45:00Z"));
        assertThat(windows).allSatisfy(window ->
                assertThat(window.candidateStarts(sunday, TORONTO, 45)).isEmpty());
    }

    private static WeeklyOpening rule(
            DayOfWeek day, String opens, String closes, boolean overnight) {
        return new WeeklyOpening(
                Set.of(day), LocalTime.parse(opens), LocalTime.parse(closes), overnight);
    }

    private static OpeningWindow utc(String opens, String closes) {
        return new OpeningWindow(Instant.parse(opens), Instant.parse(closes));
    }
}
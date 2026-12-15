package com.example.reserveslate.availability;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import com.example.reserveslate.business.BusinessSettings;
import com.example.reserveslate.business.WeeklyOpening;
import org.junit.jupiter.api.Test;

import static java.time.DayOfWeek.FRIDAY;
import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.SUNDAY;
import static java.time.OffsetDateTime.parse;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class WeeklyScheduleTests {

    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    private static final LocalDate JANUARY_6 = LocalDate.of(2025, 1, 6);

    @Test
    void overlappingAndTouchingRulesMakeOneContinuousOpening() {
        var settings = business(TORONTO,
                rule(MONDAY, "10:15", "11:00", false),
                rule(MONDAY, "09:15", "09:45", false),
                rule(MONDAY, "09:00", "10:00", false),
                rule(MONDAY, "09:45", "10:15", false),
                rule(MONDAY, "09:00", "10:00", false));

        assertThat(WeeklySchedule.candidateStarts(settings, JANUARY_6, 90)).containsExactly(
                parse("2025-01-06T09:00-05:00"), parse("2025-01-06T09:15-05:00"),
                parse("2025-01-06T09:30-05:00"));
        assertThat(WeeklySchedule.candidateStarts(settings, JANUARY_6, 30))
                .hasSize(7).doesNotHaveDuplicates();
    }

    @Test
    void aOneMinuteClosureSplitsTheDayEvenBetweenGridTimes() {
        var settings = business(ZoneId.of("America/Vancouver"),
                rule(MONDAY, "10:01", "11:30", false),
                rule(MONDAY, "09:00", "10:00", false));

        assertThat(WeeklySchedule.candidateStarts(settings, JANUARY_6, 60)).containsExactly(
                parse("2025-01-06T09:00-08:00"), parse("2025-01-06T10:15-08:00"),
                parse("2025-01-06T10:30-08:00"));
    }

    @Test
    void adjacentSundayAndMondayRulesSupportBothSearchDates() {
        var sunday = LocalDate.of(2025, 1, 12);
        var settings = business(TORONTO,
                rule(SUNDAY, "23:30", "00:30", true),
                rule(MONDAY, "00:30", "01:15", false));

        assertThat(WeeklySchedule.candidateStarts(settings, sunday, 60)).containsExactly(
                parse("2025-01-12T23:30-05:00"), parse("2025-01-12T23:45-05:00"));
        assertThat(WeeklySchedule.candidateStarts(settings, sunday.plusDays(1), 60)).containsExactly(
                parse("2025-01-13T00:00-05:00"), parse("2025-01-13T00:15-05:00"));
    }

    @Test
    void fridayAloneCanSupplySaturdayStarts() {
        var saturday = LocalDate.of(2025, 1, 11);
        var settings = business(TORONTO, rule(FRIDAY, "23:45", "00:45", true));

        assertThat(WeeklySchedule.candidateStarts(settings, saturday, 30)).containsExactly(
                parse("2025-01-11T00:00-05:00"), parse("2025-01-11T00:15-05:00"));
        assertThat(WeeklySchedule.candidateStarts(settings, saturday.plusDays(1), 30)).isEmpty();
    }

    @Test
    void repeatedLocalTimesRemainDistinctAndCannotBridgeAClosure() {
        var sunday = LocalDate.of(2025, 11, 2);
        var settings = business(TORONTO,
                rule(SUNDAY, "01:20", "01:40", false),
                rule(SUNDAY, "01:15", "01:45", false));

        assertThat(WeeklySchedule.candidateStarts(settings, sunday, 30)).containsExactly(
                parse("2025-11-02T01:15-04:00"), parse("2025-11-02T01:15-05:00"));
        assertThat(WeeklySchedule.candidateStarts(settings, sunday, 45)).isEmpty();
    }

    @Test
    void emptyScheduleStillValidatesTheBookingLength() {
        var settings = business(TORONTO);

        assertThat(WeeklySchedule.candidateStarts(settings, JANUARY_6, 30)).isEmpty();
        assertThatIllegalArgumentException()
                .isThrownBy(() -> WeeklySchedule.candidateStarts(settings, JANUARY_6, 46));
    }

    private static BusinessSettings business(ZoneId zone, WeeklyOpening... rules) {
        return new BusinessSettings("Test business", zone, List.of(), List.of(rules));
    }

    private static WeeklyOpening rule(
            DayOfWeek day, String opens, String closes, boolean overnight) {
        return new WeeklyOpening(Set.of(day), LocalTime.parse(opens), LocalTime.parse(closes), overnight);
    }
}

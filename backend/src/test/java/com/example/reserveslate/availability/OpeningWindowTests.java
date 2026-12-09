package com.example.reserveslate.availability;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static java.time.OffsetDateTime.parse;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class OpeningWindowTests {

    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    private static final LocalDate MONDAY = LocalDate.of(2025, 1, 6);
    private static final OpeningWindow CEDAR_QUAY =
            window("2025-01-06T08:10-05:00", "2025-01-06T18:00-05:00");

    @ParameterizedTest
    @CsvSource({
            "30,  17:30, 38",
            "45,  17:15, 37",
            "60,  17:00, 36",
            "75,  16:45, 35",
            "90,  16:30, 34",
            "105, 16:15, 33",
            "120, 16:00, 32"
    })
    void eachLengthFitsOnTheGrid(int minutes, String lastStart, int count) {
        var starts = CEDAR_QUAY.candidateStarts(MONDAY, TORONTO, minutes);

        assertThat(starts).hasSize(count).doesNotHaveDuplicates();
        assertThat(starts).allMatch(start -> start.getMinute() % 15 == 0);
        assertThat(starts.getFirst().toLocalTime()).isEqualTo(LocalTime.of(8, 15));
        assertThat(starts.getLast().toLocalTime()).isEqualTo(LocalTime.parse(lastStart));
    }

    @ParameterizedTest
    @ValueSource(ints = {15, 46, 135})
    void rejectsUnsupportedLengths(int minutes) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> CEDAR_QUAY.candidateStarts(MONDAY, TORONTO, minutes));
    }

    @Test
    void saturdaySearchIncludesTheSaturdayPartOfAFridayOpening() {
        var overnight = window("2025-01-10T23:45-05:00", "2025-01-11T00:45-05:00");

        assertThat(overnight.candidateStarts(LocalDate.of(2025, 1, 11), TORONTO, 30))
                .containsExactly(
                        parse("2025-01-11T00:00-05:00"),
                        parse("2025-01-11T00:15-05:00"));
    }

    @Test
    void springClockChangeUsesElapsedBookingMinutes() {
        var day = LocalDate.of(2025, 3, 9);
        var opening = window("2025-03-09T01:45-05:00", "2025-03-09T03:15-04:00");

        assertThat(opening.candidateStarts(day, TORONTO, 30))
                .containsExactly(parse("2025-03-09T01:45-05:00"));
        assertThat(opening.candidateStarts(day, TORONTO, 45)).isEmpty();
    }

    @Test
    void repeatedClockTimesKeepTheirOffsetsAndChronologicalOrder() {
        var day = LocalDate.of(2025, 11, 2);
        var opening = window("2025-11-02T01:30-04:00", "2025-11-02T02:00-05:00");

        assertThat(opening.candidateStarts(day, TORONTO, 30))
                .containsExactly(
                        parse("2025-11-02T01:30-04:00"),
                        parse("2025-11-02T01:45-04:00"),
                        parse("2025-11-02T01:00-05:00"),
                        parse("2025-11-02T01:15-05:00"),
                        parse("2025-11-02T01:30-05:00"));
    }

    private static OpeningWindow window(String opensAt, String closesAt) {
        return new OpeningWindow(parse(opensAt).toInstant(), parse(closesAt).toInstant());
    }
}
package com.example.reserveslate.availability;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import com.example.reserveslate.business.BusinessSettings;
import com.example.reserveslate.business.WeeklyOpening;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;

import static java.time.DayOfWeek.MONDAY;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingStartsController.class)
class BookingStartsControllerTests {

    private static final String PATH = "/api/business/booking-starts";

    @Autowired
    MockMvc mvc;

    @TestBean
    Clock clock;

    @TestBean
    BusinessSettings business;

    static Clock clock() {
        // Monday at 09:07 in Toronto.
        return Clock.fixed(Instant.parse("2025-01-06T14:07:00Z"), ZoneOffset.UTC);
    }

    static BusinessSettings business() {
        var opening = new WeeklyOpening(Set.of(MONDAY), LocalTime.of(9, 0), LocalTime.of(10, 0), false);
        return new BusinessSettings("Test Studio", ZoneId.of("America/Toronto"), List.of(), List.of(opening));
    }

    @Test
    void returnsOnlyUpcomingStartsThatFitBeforeClosing() throws Exception {
        mvc.perform(get(PATH).param("date", "2025-01-06").param("lengthMinutes", "30"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.date").value("2025-01-06"))
                .andExpect(jsonPath("$.timeZone").value("America/Toronto"))
                .andExpect(jsonPath("$.lengthMinutes").value(30))
                .andExpect(jsonPath("$.starts.length()").value(2))
                .andExpect(jsonPath("$.starts[0]").value("2025-01-06T09:15:00-05:00"))
                .andExpect(jsonPath("$.starts[1]").value("2025-01-06T09:30:00-05:00"));
    }

    @Test
    void aClosedDayReturnsAnEmptyArray() throws Exception {
        mvc.perform(get(PATH).param("date", "2025-01-07").param("lengthMinutes", "30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.starts").isArray())
                .andExpect(jsonPath("$.starts").isEmpty());
    }

    @Test
    void rejectsAnUnsupportedLength() throws Exception {
        mvc.perform(get(PATH).param("date", "2025-01-06").param("lengthMinutes", "46"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsAnInvalidCalendarDate() throws Exception {
        mvc.perform(get(PATH).param("date", "2025-02-30").param("lengthMinutes", "30"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requiresTheBookingLength() throws Exception {
        mvc.perform(get(PATH).param("date", "2025-01-06"))
                .andExpect(status().isBadRequest());
    }
}

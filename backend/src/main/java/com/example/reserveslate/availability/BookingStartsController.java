package com.example.reserveslate.availability;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.example.reserveslate.business.BusinessSettings;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookingStartsController {

    private final BusinessSettings business;
    private final Clock clock;

    public BookingStartsController(BusinessSettings business, Clock clock) {
        this.business = business;
        this.clock = clock;
    }

    @GetMapping("/api/business/booking-starts")
    public ResponseEntity<BookingStarts> bookingStarts(
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam("lengthMinutes") int lengthMinutes) {
        if (!OpeningWindow.supportsLength(lengthMinutes)) {
            return ResponseEntity.badRequest().build();
        }

        var starts = WeeklySchedule.upcomingStarts(business, date, lengthMinutes, clock.instant())
                .stream()
                .map(DateTimeFormatter.ISO_OFFSET_DATE_TIME::format)
                .toList();
        var result = new BookingStarts(date, business.timeZone().getId(), lengthMinutes, starts);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result);
    }

    public record BookingStarts(LocalDate date, String timeZone, int lengthMinutes, List<String> starts) {
    }
}

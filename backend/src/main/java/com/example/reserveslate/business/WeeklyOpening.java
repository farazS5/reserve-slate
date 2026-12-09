package com.example.reserveslate.business;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.util.Assert;

public record WeeklyOpening(
        Set<DayOfWeek> days,
        @DateTimeFormat(pattern = "HH:mm") LocalTime opensAt,
        @DateTimeFormat(pattern = "HH:mm") LocalTime closesAt,
        @DefaultValue("false") boolean closesNextDay) {

    public WeeklyOpening {
        Assert.notEmpty(days, "Set at least one opening day");
        Assert.notNull(opensAt, "Set opens-at");
        Assert.notNull(closesAt, "Set closes-at");
        Assert.isTrue(closesNextDay || closesAt.isAfter(opensAt),
                "closes-at must be later than opens-at for a same-day opening");
        days = Set.copyOf(days);
    }
}
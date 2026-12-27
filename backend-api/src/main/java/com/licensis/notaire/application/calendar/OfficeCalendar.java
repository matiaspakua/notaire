package com.licensis.notaire.application.calendar;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.stereotype.Component;

import com.licensis.notaire.application.port.out.mfa.ClockPort;

/**
 * The office's calendar day (#2617, owner decision on #1339). "Today" is the day in
 * America/Argentina/Buenos_Aires of the instant from {@link ClockPort}, never the
 * server's own zone.
 */
@Component
public class OfficeCalendar {

    public static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    private final ClockPort clock;

    public OfficeCalendar(ClockPort clock) {
        this.clock = clock;
    }

    public LocalDate today() {
        return clock.now().atZone(ZONE).toLocalDate();
    }
}

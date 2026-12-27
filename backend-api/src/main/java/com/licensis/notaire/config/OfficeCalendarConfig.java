package com.licensis.notaire.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.licensis.notaire.application.calendar.OfficeCalendar;
import com.licensis.notaire.application.port.out.mfa.ClockPort;

/**
 * Wires the office calendar without putting Spring on the application type (#2617).
 */
@Configuration
public class OfficeCalendarConfig {

    @Bean
    OfficeCalendar officeCalendar(ClockPort clock) {
        return new OfficeCalendar(clock);
    }
}

package com.licensis.notaire.config;

import java.time.LocalDate;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import com.licensis.notaire.adapter.in.web.support.CalendarDayParser;

/**
 * Query parameters that carry a calendar day use the same strict parser as JSON (#2617).
 */
@Component
public class CalendarDayConverter implements Converter<String, LocalDate> {

    @Override
    public LocalDate convert(String source) {
        return CalendarDayParser.parse(source);
    }
}

package com.licensis.notaire.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Query parameters that carry a calendar day use the strict parser (#2617).
 */
@Configuration
public class CalendarDayWebConfig implements WebMvcConfigurer {

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(new CalendarDayConverter());
    }
}

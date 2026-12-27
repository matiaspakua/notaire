package com.licensis.notaire.adapter.in.web.support;

import java.time.LocalDate;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.module.SimpleModule;

/**
 * HTTP JSON reads and writes a calendar day as {@code yyyy-MM-dd} (#2617). A time, a
 * zone, a number or an array is refused; the 400 names the field and does not echo
 * the value.
 */
@Configuration
public class CalendarDayJson {

    @Bean
    SimpleModule calendarDayModule() {
        SimpleModule module = new SimpleModule("calendar-days");
        module.addDeserializer(LocalDate.class, new Deserializer());
        module.addSerializer(LocalDate.class, new Serializer());
        return module;
    }

    static final class Deserializer extends ValueDeserializer<LocalDate> {
        @Override
        public LocalDate deserialize(JsonParser parser, DeserializationContext context) throws JacksonException {
            JsonToken token = parser.currentToken();
            if (token == JsonToken.VALUE_NULL) {
                return null;
            }
            if (token != JsonToken.VALUE_STRING) {
                throw DatabindException.from(parser, "unreadable calendar day");
            }
            try {
                return CalendarDayParser.parse(parser.getValueAsString());
            } catch (IllegalArgumentException e) {
                throw DatabindException.from(parser, "unreadable calendar day");
            }
        }
    }

    static final class Serializer extends ValueSerializer<LocalDate> {
        @Override
        public void serialize(LocalDate value, JsonGenerator generator, SerializationContext context)
                throws JacksonException {
            generator.writeString(value.toString());
        }
    }
}

package com.example.users.config;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LocalTimestampFormatter {

    private final ZoneId zoneId;
    private final DateTimeFormatter formatter;

    public LocalTimestampFormatter(@Value("${app.time.local-zone:Europe/Rome}") String localZone) {
        this.zoneId = ZoneId.of(localZone);
        this.formatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME.withZone(this.zoneId);
    }

    public String format(Instant instant) {
        if (instant == null) {
            return null;
        }
        return formatter.format(instant);
    }

    public String zoneId() {
        return zoneId.getId();
    }
}

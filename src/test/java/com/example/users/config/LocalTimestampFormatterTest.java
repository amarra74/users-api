package com.example.users.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class LocalTimestampFormatterTest {

    @Test
    void formatsUtcInstantUsingConfiguredLocalZone() {
        LocalTimestampFormatter formatter = new LocalTimestampFormatter("Europe/Rome");

        String formatted = formatter.format(Instant.parse("2026-07-06T15:26:20.231Z"));

        assertThat(formatted).isEqualTo("2026-07-06T17:26:20.231+02:00");
        assertThat(formatter.zoneId()).isEqualTo("Europe/Rome");
    }
}

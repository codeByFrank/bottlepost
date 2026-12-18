package com.codebyfrank.bottlepost.config;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdjustableClockTest {

    private static final Instant NOW = Instant.parse("2026-12-15T09:00:00Z");
    private final AdjustableClock clock = new AdjustableClock(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void withoutMoving_showsTheBaseTime() {
        assertThat(clock.instant()).isEqualTo(NOW);
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);
    }

    @Test
    void moveForward_addsUp_andResetGoesBack() {
        clock.moveForward(Duration.ofDays(1));
        clock.moveForward(Duration.ofDays(7));

        assertThat(clock.instant()).isEqualTo(NOW.plus(Duration.ofDays(8)));
        assertThat(clock.getOffset()).isEqualTo(Duration.ofDays(8));

        clock.reset();

        assertThat(clock.instant()).isEqualTo(NOW);
    }

    @Test
    void withZone_isNotSupported() {
        ZoneId berlin = ZoneId.of("Europe/Berlin");

        assertThatThrownBy(() -> clock.withZone(berlin)).isInstanceOf(UnsupportedOperationException.class);
    }
}

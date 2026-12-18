package com.codebyfrank.bottlepost.service;

import com.codebyfrank.bottlepost.config.AdjustableClock;
import com.codebyfrank.bottlepost.model.DemoStep;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DemoServiceTest {

    private static final Clock FIXED = Clock.fixed(Instant.parse("2026-12-15T09:00:00Z"), ZoneOffset.UTC);

    @Test
    void demoModeOn_movesForwardAndResets() {
        DemoService service = new DemoService(new AdjustableClock(FIXED));

        assertThat(service.status().offsetSeconds()).isZero();
        assertThat(service.moveForward(DemoStep.ONE_DAY).offsetSeconds()).isEqualTo(86_400);
        assertThat(service.moveForward(DemoStep.ONE_WEEK).offsetSeconds()).isEqualTo(8 * 86_400);
        assertThat(service.reset().offsetSeconds()).isZero();
    }

    @Test
    void demoModeOff_answersNotFound() {
        DemoService service = new DemoService(FIXED);

        assertNotFound(() -> service.status());
        assertNotFound(() -> service.moveForward(DemoStep.ONE_DAY));
        assertNotFound(() -> service.reset());
    }

    private static void assertNotFound(Runnable call) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}

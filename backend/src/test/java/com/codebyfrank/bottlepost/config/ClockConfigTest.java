package com.codebyfrank.bottlepost.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ClockConfigTest {

    private final ClockConfig config = new ClockConfig();

    @Test
    void demoModeOff_usesTheNormalClock() {
        assertThat(config.clock(false)).isNotInstanceOf(AdjustableClock.class);
    }

    @Test
    void demoModeOn_usesTheAdjustableClock() {
        assertThat(config.clock(true)).isInstanceOf(AdjustableClock.class);
    }
}

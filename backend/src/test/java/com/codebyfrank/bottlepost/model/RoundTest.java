package com.codebyfrank.bottlepost.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class RoundTest {

    private static final Instant WRITING_ENDS_AT = Instant.parse("2026-12-15T09:00:00Z");
    private static final Instant OPENS_AT = Instant.parse("2030-01-01T00:00:00Z");
    private final Round round = new Round(null, 1, WRITING_ENDS_AT, OPENS_AT);

    @Test
    void stateAt_oneSecondBeforeEndOfWriting_isWriting() {
        assertThat(round.stateAt(WRITING_ENDS_AT.minusSeconds(1))).isEqualTo(BottleState.WRITING);
    }

    @Test
    void stateAt_exactlyAtEndOfWriting_isSealed() {
        assertThat(round.stateAt(WRITING_ENDS_AT)).isEqualTo(BottleState.SEALED);
    }

    @Test
    void stateAt_oneSecondBeforeOpening_isSealed() {
        assertThat(round.stateAt(OPENS_AT.minusSeconds(1))).isEqualTo(BottleState.SEALED);
    }

    @Test
    void stateAt_exactlyAtOpening_isOpened() {
        assertThat(round.stateAt(OPENS_AT)).isEqualTo(BottleState.OPENED);
    }

    @Test
    void stateAt_afterOpening_isOpened() {
        assertThat(round.stateAt(OPENS_AT.plusSeconds(1))).isEqualTo(BottleState.OPENED);
    }
}
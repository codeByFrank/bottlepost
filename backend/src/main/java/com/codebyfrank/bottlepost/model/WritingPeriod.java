package com.codebyfrank.bottlepost.model;

import java.time.Duration;

public enum WritingPeriod {
    ONE_DAY(Duration.ofDays(1)),
    ONE_WEEK(Duration.ofDays(7)),
    TWO_WEEKS(Duration.ofDays(14)),
    THREE_WEEKS(Duration.ofDays(21)),
    FOUR_WEEKS(Duration.ofDays(28));

    private final Duration duration;

    WritingPeriod(Duration duration) {
        this.duration = duration;
    }

    public Duration getDuration() {
        return duration;
    }
}

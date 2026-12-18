package com.codebyfrank.bottlepost.model;

import java.time.Duration;

public enum DemoStep {
    ONE_DAY(Duration.ofDays(1)),
    ONE_WEEK(Duration.ofDays(7));

    private final Duration duration;

    DemoStep(Duration duration) {
        this.duration = duration;
    }

    public Duration getDuration() {
        return duration;
    }
}

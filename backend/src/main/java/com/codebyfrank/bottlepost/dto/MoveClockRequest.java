package com.codebyfrank.bottlepost.dto;

import com.codebyfrank.bottlepost.model.DemoStep;
import jakarta.validation.constraints.NotNull;

public record MoveClockRequest(@NotNull(message = "Please choose a step.") DemoStep step) {
}

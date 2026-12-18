package com.codebyfrank.bottlepost.dto;

import jakarta.validation.constraints.NotNull;

public record MarkGoalRequest(
        @NotNull(message = "Please say whether the goal was reached.")
        Boolean reached) {
}

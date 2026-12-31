package com.codebyfrank.bottlepost.dto;

import com.codebyfrank.bottlepost.model.WritingPeriod;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record ThrowBackRequest(
        @NotNull(message = "Please choose a writing period.")
        WritingPeriod writingPeriod,

        @NotNull(message = "Please choose an opening date.")
        Instant opensAt) {
}

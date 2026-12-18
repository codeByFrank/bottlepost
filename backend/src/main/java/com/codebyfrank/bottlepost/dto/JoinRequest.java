package com.codebyfrank.bottlepost.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record JoinRequest(
        @NotNull(message = "The invite code is missing.")
        @Pattern(regexp = "[0-9a-f]{32}", message = "The invite code is not valid.")
        String code) {
}

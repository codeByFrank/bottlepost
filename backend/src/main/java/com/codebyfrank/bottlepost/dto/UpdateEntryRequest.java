package com.codebyfrank.bottlepost.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateEntryRequest(
        @NotBlank(message = "Please write a message.")
        @Size(max = 5000, message = "The message can have at most 5,000 characters.")
        String text) {
}

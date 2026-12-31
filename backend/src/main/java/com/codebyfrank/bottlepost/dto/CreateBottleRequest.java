package com.codebyfrank.bottlepost.dto;

import com.codebyfrank.bottlepost.model.WritingPeriod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public record CreateBottleRequest(
        @NotBlank(message = "Please give the bottle a title.")
        @Size(max = 100, message = "The title can have at most 100 characters.")
        String title,

        @NotBlank(message = "Please write a message.")
        @Size(max = 5000, message = "The message can have at most 5,000 characters.")
        String text,

        @NotNull(message = "Please choose a writing period.")
        WritingPeriod writingPeriod,

        @NotNull(message = "Please choose an opening date.")
        Instant opensAt,

        @Size(max = 5, message = "An entry can have at most 5 goals.")
        List<@NotBlank(message = "A goal cannot be empty.")
             @Size(max = 100, message = "A goal can have at most 100 characters.") String> goals,

        @Valid
        MemoryLinkRequest link) {
}
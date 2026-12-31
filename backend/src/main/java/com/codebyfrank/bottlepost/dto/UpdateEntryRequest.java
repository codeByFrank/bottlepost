package com.codebyfrank.bottlepost.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Without {@code goals} the goals stay as they are; an empty list removes them.
 * Without {@code link} the memory link stays as it is; a link with an empty {@code url} removes it.
 */
public record UpdateEntryRequest(
        @NotBlank(message = "Please write a message.")
        @Size(max = 5000, message = "The message can have at most 5,000 characters.")
        String text,

        @Size(max = 5, message = "An entry can have at most 5 goals.")
        List<@NotBlank(message = "A goal cannot be empty.")
             @Size(max = 100, message = "A goal can have at most 100 characters.") String> goals,

        @Valid
        MemoryLinkRequest link) {
}

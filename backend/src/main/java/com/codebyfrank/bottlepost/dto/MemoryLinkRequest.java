package com.codebyfrank.bottlepost.dto;

import jakarta.validation.constraints.Size;

/**
 * The memory link sent with an entry. An empty {@code url} removes the link.
 * What a valid link is, beyond the lengths, is checked by {@code MemoryLinkReader}.
 */
public record MemoryLinkRequest(
        @Size(max = 2048, message = "The link can have at most 2,048 characters.")
        String url,

        @Size(max = 80, message = "The label can have at most 80 characters.")
        String label,

        @Size(max = 240, message = "The note can have at most 240 characters.")
        String note) {
}

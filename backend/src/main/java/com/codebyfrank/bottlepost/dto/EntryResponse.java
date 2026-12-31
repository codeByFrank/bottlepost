package com.codebyfrank.bottlepost.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/** {@code link} is the memory link of the entry; it is missing if the entry has none. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record EntryResponse(String authorName, boolean mine, String text, List<GoalResponse> goals,
                            MemoryLinkResponse link) {
}

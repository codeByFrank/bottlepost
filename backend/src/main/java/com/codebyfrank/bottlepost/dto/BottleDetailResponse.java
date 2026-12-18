package com.codebyfrank.bottlepost.dto;

import com.codebyfrank.bottlepost.model.BottleState;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * {@code serverTime} is the server's current time (from its clock, which can be moved in demo mode),
 * so the client counts down against the same time the server uses for the state.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record BottleDetailResponse(UUID id, String title, Instant writingEndsAt, Instant opensAt, BottleState state,
                                   Instant serverTime, boolean createdByMe, List<MemberResponse> members,
                                   String text, List<EntryResponse> entries) {
}

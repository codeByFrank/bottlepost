package com.codebyfrank.bottlepost.dto;

import com.codebyfrank.bottlepost.model.BottleState;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record BottleDetailResponse(UUID id, String title, Instant writingEndsAt, Instant opensAt, BottleState state,
                                   boolean createdByMe, List<MemberResponse> members, String text,
                                   List<EntryResponse> entries) {
}

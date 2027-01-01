package com.codebyfrank.bottlepost.dto;

import com.codebyfrank.bottlepost.model.BottleState;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * {@code serverTime} is the server's current time (from its clock, which can be moved in demo mode),
 * so the client counts down against the same time the server uses for the state.
 * {@code text}, {@code goals} and {@code link} are the user's own entry; like the text, the goals and the
 * memory link are missing while sealed.
 * The dates, the state and the entries belong to the current round ({@code round}); {@code earlierRounds} are the
 * opened rounds before it that the user was a member of.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record BottleDetailResponse(UUID id, String title, int round, Instant writingEndsAt, Instant opensAt,
                                   BottleState state,
                                   Instant serverTime, boolean createdByMe, List<MemberResponse> members,
                                   String text, List<GoalResponse> goals, MemoryLinkResponse link,
                                   List<EntryResponse> entries,
                                   List<RoundResponse> earlierRounds) {
}

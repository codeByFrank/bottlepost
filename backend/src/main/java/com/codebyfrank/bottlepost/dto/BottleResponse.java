package com.codebyfrank.bottlepost.dto;

import com.codebyfrank.bottlepost.model.BottleState;

import java.time.Instant;
import java.util.UUID;

public record BottleResponse(UUID id, String title, Instant writingEndsAt, Instant opensAt, BottleState state) {
}

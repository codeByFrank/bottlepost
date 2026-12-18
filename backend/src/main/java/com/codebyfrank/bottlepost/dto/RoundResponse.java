package com.codebyfrank.bottlepost.dto;

import java.time.Instant;
import java.util.List;

/** An earlier, opened round of a bottle with all its entries. */
public record RoundResponse(int number, Instant writingEndsAt, Instant opensAt, List<EntryResponse> entries) {
}

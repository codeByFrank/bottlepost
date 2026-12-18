package com.codebyfrank.bottlepost.dto;

import java.util.List;

public record EntryResponse(String authorName, boolean mine, String text, List<GoalResponse> goals) {
}

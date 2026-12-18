package com.codebyfrank.bottlepost.dto;

import com.codebyfrank.bottlepost.model.Goal;
import com.fasterxml.jackson.annotation.JsonInclude;

/** {@code reached} is missing until the author has marked the goal. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record GoalResponse(int position, String text, Boolean reached) {

    public static GoalResponse of(Goal goal) {
        return new GoalResponse(goal.getPosition(), goal.getText(), goal.getReached());
    }
}

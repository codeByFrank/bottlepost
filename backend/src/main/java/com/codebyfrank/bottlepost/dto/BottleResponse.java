package com.codebyfrank.bottlepost.dto;

import com.codebyfrank.bottlepost.model.Bottle;
import com.codebyfrank.bottlepost.model.BottleState;
import com.codebyfrank.bottlepost.model.Round;

import java.time.Instant;
import java.util.UUID;

public record BottleResponse(UUID id, String title, Instant writingEndsAt, Instant opensAt, BottleState state) {

    public static BottleResponse of(Round round, Instant now) {
        Bottle bottle = round.getBottle();
        return new BottleResponse(bottle.getId(), bottle.getTitle(), round.getWritingEndsAt(), round.getOpensAt(),
                round.stateAt(now));
    }
}

package com.codebyfrank.bottlepost.dto;

import com.codebyfrank.bottlepost.model.Bottle;
import com.codebyfrank.bottlepost.model.BottleState;
import com.codebyfrank.bottlepost.model.Round;

import java.time.Instant;
import java.util.UUID;

/** {@code round} is the number of the bottle's current round; it is 2 or more once the bottle was thrown back. */
public record BottleResponse(UUID id, String title, int round, Instant writingEndsAt, Instant opensAt,
                             BottleState state) {

    public static BottleResponse of(Round round, Instant now) {
        Bottle bottle = round.getBottle();
        return new BottleResponse(bottle.getId(), bottle.getTitle(), round.getNumber(), round.getWritingEndsAt(),
                round.getOpensAt(),
                round.stateAt(now));
    }
}

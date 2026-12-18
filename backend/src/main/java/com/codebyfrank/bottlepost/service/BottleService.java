package com.codebyfrank.bottlepost.service;

import com.codebyfrank.bottlepost.dto.BottleDetailResponse;
import com.codebyfrank.bottlepost.dto.BottleResponse;
import com.codebyfrank.bottlepost.dto.CreateBottleRequest;
import com.codebyfrank.bottlepost.exception.InvalidFieldException;
import com.codebyfrank.bottlepost.model.AppUser;
import com.codebyfrank.bottlepost.model.Bottle;
import com.codebyfrank.bottlepost.model.BottleState;
import com.codebyfrank.bottlepost.model.Entry;
import com.codebyfrank.bottlepost.model.Round;
import com.codebyfrank.bottlepost.repository.AppUserRepository;
import com.codebyfrank.bottlepost.repository.BottleRepository;
import com.codebyfrank.bottlepost.repository.EntryRepository;
import com.codebyfrank.bottlepost.repository.RoundRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BottleService {

    private final AppUserRepository appUserRepository;
    private final BottleRepository bottleRepository;
    private final RoundRepository roundRepository;
    private final EntryRepository entryRepository;
    private final Clock clock;

    @Transactional
    public BottleResponse create(String githubId, CreateBottleRequest request) {
        AppUser creator = appUserRepository.findByGithubId(githubId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Instant now = Instant.now(clock);
        if (!request.opensAt().isAfter(now)) {
            throw new InvalidFieldException("opensAt", "The opening date must be in the future.");
        }

        Bottle bottle = bottleRepository.save(new Bottle(request.title().strip(), creator, now));
        Round round = roundRepository.save(new Round(bottle, 1, now, request.opensAt()));
        entryRepository.save(new Entry(round, creator, request.text(), now));

        return toResponse(round, now);
    }

    @Transactional(readOnly = true)
    public List<BottleResponse> listMine(String githubId) {
        Instant now = Instant.now(clock);
        return roundRepository.findFirstRoundsOfCreator(githubId).stream()
                .map(round -> toResponse(round, now))
                .toList();
    }

    @Transactional(readOnly = true)
    public BottleDetailResponse get(String githubId, UUID bottleId) {
        Round round = roundRepository.findFirstRoundOfOwnBottle(bottleId, githubId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bottle not found."));
        BottleState state = round.stateAt(Instant.now(clock));
        String text = null;
        if (state == BottleState.OPENED) {
            text = entryRepository.findByRoundAndAuthor_GithubId(round, githubId)
                    .map(Entry::getText)
                    .orElse(null);
        }
        Bottle bottle = round.getBottle();
        return new BottleDetailResponse(bottle.getId(), bottle.getTitle(), round.getOpensAt(), state, text);
    }

    private static BottleResponse toResponse(Round round, Instant now) {
        Bottle bottle = round.getBottle();
        return new BottleResponse(bottle.getId(), bottle.getTitle(), round.getOpensAt(), round.stateAt(now));
    }
}
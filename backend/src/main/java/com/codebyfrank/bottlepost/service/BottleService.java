package com.codebyfrank.bottlepost.service;

import com.codebyfrank.bottlepost.dto.BottleDetailResponse;
import com.codebyfrank.bottlepost.dto.BottleResponse;
import com.codebyfrank.bottlepost.dto.CreateBottleRequest;
import com.codebyfrank.bottlepost.dto.EntryResponse;
import com.codebyfrank.bottlepost.dto.MemberResponse;
import com.codebyfrank.bottlepost.exception.InvalidFieldException;
import com.codebyfrank.bottlepost.model.AppUser;
import com.codebyfrank.bottlepost.model.Bottle;
import com.codebyfrank.bottlepost.model.BottleMember;
import com.codebyfrank.bottlepost.model.BottleState;
import com.codebyfrank.bottlepost.model.Entry;
import com.codebyfrank.bottlepost.model.Invitation;
import com.codebyfrank.bottlepost.model.Round;
import com.codebyfrank.bottlepost.repository.AppUserRepository;
import com.codebyfrank.bottlepost.repository.BottleMemberRepository;
import com.codebyfrank.bottlepost.repository.BottleRepository;
import com.codebyfrank.bottlepost.repository.EntryRepository;
import com.codebyfrank.bottlepost.repository.InvitationRepository;
import com.codebyfrank.bottlepost.repository.RoundRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BottleService {

    private final AppUserRepository appUserRepository;
    private final BottleRepository bottleRepository;
    private final RoundRepository roundRepository;
    private final EntryRepository entryRepository;
    private final BottleMemberRepository bottleMemberRepository;
    private final InvitationRepository invitationRepository;
    private final Clock clock;

    @Transactional
    public BottleResponse create(String githubId, CreateBottleRequest request) {
        AppUser creator = findUser(githubId);
        Instant now = Instant.now(clock);
        Instant writingEndsAt = now.plus(request.writingPeriod().getDuration());
        if (!request.opensAt().isAfter(writingEndsAt)) {
            throw new InvalidFieldException("opensAt", "The opening date must be after the end of the writing period.");
        }

        Bottle bottle = bottleRepository.save(new Bottle(request.title().strip(), creator, now));
        Round round = roundRepository.save(new Round(bottle, 1, writingEndsAt, request.opensAt()));
        entryRepository.save(new Entry(round, creator, request.text(), now));
        bottleMemberRepository.save(new BottleMember(bottle, creator, now));
        invitationRepository.save(new Invitation(bottle, now));

        return BottleResponse.of(round, now);
    }

    @Transactional(readOnly = true)
    public List<BottleResponse> listMine(String githubId) {
        Instant now = Instant.now(clock);
        return roundRepository.findFirstRoundsOfMember(githubId).stream()
                .map(round -> BottleResponse.of(round, now))
                .toList();
    }

    @Transactional(readOnly = true)
    public BottleDetailResponse get(String githubId, UUID bottleId) {
        Round round = findMemberFirstRound(bottleId, githubId);
        Instant now = Instant.now(clock);
        BottleState state = round.stateAt(now);
        String text = null;
        if (state != BottleState.SEALED) {
            text = entryRepository.findByRoundAndAuthor_GithubId(round, githubId)
                    .map(Entry::getText)
                    .orElse(null);
        }
        return toDetail(round, state, now, githubId, text);
    }

    @Transactional
    public BottleDetailResponse updateEntry(String githubId, UUID bottleId, String text) {
        Round round = findMemberFirstRound(bottleId, githubId);
        Instant now = Instant.now(clock);
        BottleState state = round.stateAt(now);
        if (state != BottleState.WRITING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The writing period is over. The entry can no longer be changed.");
        }
        Entry entry = entryRepository.findByRoundAndAuthor_GithubId(round, githubId)
                .orElseGet(() -> new Entry(round, findUser(githubId), text, now));
        entry.changeText(text, now);
        entryRepository.save(entry);
        return toDetail(round, state, now, githubId, text);
    }

    private AppUser findUser(String githubId) {
        return appUserRepository.findByGithubId(githubId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private Round findMemberFirstRound(UUID bottleId, String githubId) {
        return roundRepository.findFirstRoundOfMemberBottle(bottleId, githubId)
                .orElseThrow(BottleService::bottleNotFound);
    }

    private static ResponseStatusException bottleNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Bottle not found.");
    }

    private BottleDetailResponse toDetail(Round round, BottleState state, Instant now, String githubId,
                                          String text) {
        Bottle bottle = round.getBottle();
        boolean createdByMe = bottle.getCreator().getGithubId().equals(githubId);
        Set<UUID> authorIds = entryRepository.findAuthorIdsByRound(round);
        List<EntryResponse> entries = null;
        if (state == BottleState.OPENED) {
            entries = entryRepository.findWithAuthorByRound(round).stream()
                    .map(entry -> new EntryResponse(entry.getAuthor().getDisplayName(),
                            entry.getAuthor().getGithubId().equals(githubId), entry.getText()))
                    .toList();
        }
        List<MemberResponse> members = bottleMemberRepository.findWithUserByBottle(bottle).stream()
                .map(member -> new MemberResponse(
                        member.getUser().getDisplayName(),
                        member.getUser().getGithubId().equals(githubId),
                        authorIds.contains(member.getUser().getId())))
                .toList();
        return new BottleDetailResponse(bottle.getId(), bottle.getTitle(), round.getWritingEndsAt(),
                round.getOpensAt(), state, now, createdByMe, members, text, entries);
    }
}

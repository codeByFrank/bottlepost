package com.codebyfrank.bottlepost.service;

import com.codebyfrank.bottlepost.dto.BottleResponse;
import com.codebyfrank.bottlepost.dto.InviteResponse;
import com.codebyfrank.bottlepost.model.AppUser;
import com.codebyfrank.bottlepost.model.Bottle;
import com.codebyfrank.bottlepost.model.BottleMember;
import com.codebyfrank.bottlepost.model.BottleState;
import com.codebyfrank.bottlepost.model.Invitation;
import com.codebyfrank.bottlepost.model.Round;
import com.codebyfrank.bottlepost.repository.AppUserRepository;
import com.codebyfrank.bottlepost.repository.BottleMemberRepository;
import com.codebyfrank.bottlepost.repository.InvitationRepository;
import com.codebyfrank.bottlepost.repository.RoundRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InvitationService {

    private final AppUserRepository appUserRepository;
    private final RoundRepository roundRepository;
    private final BottleMemberRepository bottleMemberRepository;
    private final InvitationRepository invitationRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public InviteResponse getInvite(String githubId, UUID bottleId) {
        Round round = roundRepository.findCurrentRoundOfOwnBottle(bottleId, githubId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bottle not found."));
        Invitation invitation = invitationRepository.findByBottle(round.getBottle()).orElseThrow();
        return new InviteResponse(invitation.getCode());
    }

    @Transactional
    public BottleResponse join(String githubId, String code) {
        Invitation invitation = invitationRepository.findWithBottleByCode(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found."));
        Bottle bottle = invitation.getBottle();
        Round round = roundRepository.findFirstByBottleOrderByNumberDesc(bottle).orElseThrow();
        Instant now = Instant.now(clock);

        if (!bottleMemberRepository.existsByBottleAndUser_GithubId(bottle, githubId)) {
            if (round.stateAt(now) != BottleState.WRITING) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "The writing period is over. Nobody can join this bottle anymore.");
            }
            AppUser user = appUserRepository.findByGithubId(githubId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
            bottleMemberRepository.save(new BottleMember(bottle, user, now));
        }
        return BottleResponse.of(round, now);
    }
}

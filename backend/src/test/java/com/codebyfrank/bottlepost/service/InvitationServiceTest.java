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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InvitationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-15T09:00:00Z");
    private static final AppUser MIRA = new AppUser("1001", "Mira Example", NOW);
    private static final AppUser LEA = new AppUser("2002", "Lea Example", NOW);

    private final AppUserRepository appUserRepository = mock(AppUserRepository.class);
    private final RoundRepository roundRepository = mock(RoundRepository.class);
    private final BottleMemberRepository bottleMemberRepository = mock(BottleMemberRepository.class);
    private final InvitationRepository invitationRepository = mock(InvitationRepository.class);
    private final InvitationService service = new InvitationService(appUserRepository, roundRepository,
            bottleMemberRepository, invitationRepository, Clock.fixed(NOW, ZoneOffset.UTC));

    private final Bottle bottle = new Bottle("Team bottle", MIRA, NOW.minusSeconds(86400));
    private final Invitation invitation = new Invitation(bottle, NOW.minusSeconds(86400));

    @BeforeEach
    void setUp() {
        when(appUserRepository.findByGithubId("2002")).thenReturn(Optional.of(LEA));
        when(invitationRepository.findWithBottleByCode(invitation.getCode())).thenReturn(Optional.of(invitation));
        when(invitationRepository.findByBottle(bottle)).thenReturn(Optional.of(invitation));
    }

    @Test
    void getInvite_ofOwnBottle_returnsTheCode() {
        Round round = roundEndingWritingAt(NOW.plusSeconds(60));
        when(roundRepository.findCurrentRoundOfOwnBottle(bottle.getId(), "1001")).thenReturn(Optional.of(round));

        InviteResponse response = service.getInvite("1001", bottle.getId());

        assertThat(response.code()).isEqualTo(invitation.getCode());
    }

    @Test
    void getInvite_ofABottleIDidNotCreate_isNotFound() {
        UUID bottleId = bottle.getId();
        when(roundRepository.findCurrentRoundOfOwnBottle(bottleId, "2002")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getInvite("2002", bottleId))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void join_duringTheWritingPeriod_addsTheMember() {
        roundEndingWritingAt(NOW.plusSeconds(1));

        BottleResponse response = service.join("2002", invitation.getCode());

        ArgumentCaptor<BottleMember> member = ArgumentCaptor.forClass(BottleMember.class);
        verify(bottleMemberRepository).save(member.capture());
        assertThat(member.getValue().getUser()).isSameAs(LEA);
        assertThat(member.getValue().getBottle()).isSameAs(bottle);
        assertThat(member.getValue().getJoinedAt()).isEqualTo(NOW);
        assertThat(response.id()).isEqualTo(bottle.getId());
        assertThat(response.state()).isEqualTo(BottleState.WRITING);
    }

    @Test
    void join_asExistingMember_changesNothing() {
        roundEndingWritingAt(NOW.plusSeconds(1));
        when(bottleMemberRepository.existsByBottleAndUser_GithubId(bottle, "2002")).thenReturn(true);

        service.join("2002", invitation.getCode());

        verify(bottleMemberRepository, never()).save(any());
    }

    @Test
    void join_exactlyAtTheEndOfTheWritingPeriod_isAConflict() {
        roundEndingWritingAt(NOW);
        String code = invitation.getCode();

        assertThatThrownBy(() -> service.join("2002", code))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(bottleMemberRepository, never()).save(any());
    }

    @Test
    void join_afterTheWritingPeriodAsExistingMember_returnsTheBottle() {
        roundEndingWritingAt(NOW.minusSeconds(1));
        when(bottleMemberRepository.existsByBottleAndUser_GithubId(bottle, "2002")).thenReturn(true);

        BottleResponse response = service.join("2002", invitation.getCode());

        assertThat(response.state()).isEqualTo(BottleState.SEALED);
    }

    @Test
    void join_withUnknownCode_isNotFound() {
        when(invitationRepository.findWithBottleByCode("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.join("2002", "unknown"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    private Round roundEndingWritingAt(Instant writingEndsAt) {
        Round round = new Round(bottle, 1, writingEndsAt, writingEndsAt.plusSeconds(86400));
        when(roundRepository.findFirstByBottleOrderByNumberDesc(bottle)).thenReturn(Optional.of(round));
        return round;
    }
}

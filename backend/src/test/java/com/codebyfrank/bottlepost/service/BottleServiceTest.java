package com.codebyfrank.bottlepost.service;

import com.codebyfrank.bottlepost.dto.BottleDetailResponse;
import com.codebyfrank.bottlepost.dto.BottleResponse;
import com.codebyfrank.bottlepost.dto.CreateBottleRequest;
import com.codebyfrank.bottlepost.dto.EntryResponse;
import com.codebyfrank.bottlepost.dto.GoalResponse;
import com.codebyfrank.bottlepost.dto.MemberResponse;
import com.codebyfrank.bottlepost.dto.RoundResponse;
import com.codebyfrank.bottlepost.exception.InvalidFieldException;
import com.codebyfrank.bottlepost.model.*;
import com.codebyfrank.bottlepost.repository.AppUserRepository;
import com.codebyfrank.bottlepost.repository.BottleMemberRepository;
import com.codebyfrank.bottlepost.repository.BottleRepository;
import com.codebyfrank.bottlepost.repository.EntryRepository;
import com.codebyfrank.bottlepost.repository.InvitationRepository;
import com.codebyfrank.bottlepost.repository.RoundRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BottleServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-15T09:00:00Z");
    private static final AppUser MIRA = new AppUser("1001", "Mira Example", NOW);

    private final AppUserRepository appUserRepository = mock(AppUserRepository.class);
    private final BottleRepository bottleRepository = mock(BottleRepository.class);
    private final RoundRepository roundRepository = mock(RoundRepository.class);
    private final EntryRepository entryRepository = mock(EntryRepository.class);
    private final BottleMemberRepository bottleMemberRepository = mock(BottleMemberRepository.class);
    private final InvitationRepository invitationRepository = mock(InvitationRepository.class);
    private final BottleService service = new BottleService(appUserRepository, bottleRepository,
            roundRepository, entryRepository, bottleMemberRepository, invitationRepository,
            Clock.fixed(NOW, ZoneOffset.UTC));

    @BeforeEach
    void setUp() {
        when(appUserRepository.findByGithubId("1001")).thenReturn(Optional.of(MIRA));
        when(bottleRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(roundRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(entryRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(roundRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void create_savesBottleRoundAndEntry_andReturnsBottleOpenForWriting() {
        Instant opensAt = Instant.parse("2030-01-01T00:00:00Z");

        BottleResponse response = service.create("1001",
                new CreateBottleRequest("  Us in four years ", "Dear future us", WritingPeriod.ONE_WEEK, opensAt, null, null));

        assertThat(response.title()).isEqualTo("Us in four years");
        assertThat(response.opensAt()).isEqualTo(opensAt);
        assertThat(response.writingEndsAt()).isEqualTo(NOW.plus(Duration.ofDays(7)));
        assertThat(response.state()).isEqualTo(BottleState.WRITING);

        ArgumentCaptor<Round> round = ArgumentCaptor.forClass(Round.class);
        verify(roundRepository).save(round.capture());
        assertThat(round.getValue().getNumber()).isEqualTo(1);
        assertThat(round.getValue().getWritingEndsAt()).isEqualTo(NOW.plus(Duration.ofDays(7)));

        ArgumentCaptor<Entry> entry = ArgumentCaptor.forClass(Entry.class);
        verify(entryRepository).save(entry.capture());
        assertThat(entry.getValue().getText()).isEqualTo("Dear future us");
        assertThat(entry.getValue().getAuthor()).isSameAs(MIRA);

        ArgumentCaptor<BottleMember> member = ArgumentCaptor.forClass(BottleMember.class);
        verify(bottleMemberRepository).save(member.capture());
        assertThat(member.getValue().getUser()).isSameAs(MIRA);

        ArgumentCaptor<Invitation> invitation = ArgumentCaptor.forClass(Invitation.class);
        verify(invitationRepository).save(invitation.capture());
        assertThat(invitation.getValue().getCode()).hasSize(32);
        assertThat(invitation.getValue().getBottle()).isSameAs(member.getValue().getBottle());
    }

    @Test
    void create_withOpeningDateAtTheEndOfTheWritingPeriod_isRejected() {
        CreateBottleRequest request = new CreateBottleRequest("Title", "Text", WritingPeriod.ONE_DAY,
                NOW.plus(Duration.ofDays(1)), null, null);

        assertThatThrownBy(() -> service.create("1001", request))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessageContaining("after the end of the writing period");
        verify(bottleRepository, never()).save(any());
    }

    @Test
    void create_withOpeningDateOneSecondAfterTheWritingPeriod_isAccepted() {
        CreateBottleRequest request = new CreateBottleRequest("Title", "Text", WritingPeriod.ONE_DAY,
                NOW.plus(Duration.ofDays(1)).plusSeconds(1), null, null);

        assertThat(service.create("1001", request).state()).isEqualTo(BottleState.WRITING);
    }

    @Test
    void listMine_computesTheStateOfEachBottleWithTheClock() {
        Bottle past = new Bottle("Last year", MIRA, NOW.minusSeconds(400 * 86400L));
        Bottle future = new Bottle("Next year", MIRA, NOW);
        when(roundRepository.findCurrentRoundsOfMember("1001")).thenReturn(List.of(
                new Round(past, 1, NOW.minusSeconds(400 * 86400L), NOW.minusSeconds(1)),
                new Round(future, 1, NOW, NOW.plusSeconds(365 * 86400L))));

        List<BottleResponse> bottles = service.listMine("1001");

        assertThat(bottles).extracting(BottleResponse::title).containsExactly("Last year", "Next year");
        assertThat(bottles).extracting(BottleResponse::state)
                .containsExactly(BottleState.OPENED, BottleState.SEALED);
    }

    @Test
    void get_oneSecondBeforeOpening_isSealedAndDoesNotLoadTheText() {
        Round round = ownRoundOpeningAt(NOW.plusSeconds(1));

        BottleDetailResponse response = service.get("1001", round.getBottle().getId());

        assertThat(response.state()).isEqualTo(BottleState.SEALED);
        assertThat(response.text()).isNull();
        assertThat(response.goals()).isNull();
        assertThat(response.entries()).isNull();
        verify(entryRepository, never()).findByRoundAndAuthor_GithubId(any(), any());
        verify(entryRepository, never()).findWithAuthorByRound(any());
    }

    @Test
    void get_exactlyAtOpening_isOpenedWithText() {
        Round round = ownRoundOpeningAt(NOW);

        BottleDetailResponse response = service.get("1001", round.getBottle().getId());

        assertThat(response.state()).isEqualTo(BottleState.OPENED);
        assertThat(response.text()).isEqualTo("Dear future us");
    }

    @Test
    void get_exactlyAtOpening_containsTheEntriesOfAllMembers() {
        AppUser lea = new AppUser("2002", "Lea Example", NOW);
        Round round = ownRoundOpeningAt(NOW);
        when(entryRepository.findWithAuthorByRound(round)).thenReturn(List.of(
                new Entry(round, MIRA, "Dear future us", NOW.minusSeconds(7200)),
                new Entry(round, lea, "Lea's words", NOW.minusSeconds(3600))));

        BottleDetailResponse response = service.get("1001", round.getBottle().getId());

        assertThat(response.entries()).containsExactly(
                new EntryResponse("Mira Example", true, "Dear future us", List.of(), null),
                new EntryResponse("Lea Example", false, "Lea's words", List.of(), null));
    }

    @Test
    void get_afterOpening_isOpenedWithText() {
        Round round = ownRoundOpeningAt(NOW.minusSeconds(1));

        BottleDetailResponse response = service.get("1001", round.getBottle().getId());

        assertThat(response.state()).isEqualTo(BottleState.OPENED);
        assertThat(response.text()).isEqualTo("Dear future us");
        assertThat(response.title()).isEqualTo("Letter to myself");
    }

    @Test
    void get_bottleThatIsNotOwnOrDoesNotExist_isNotFound() {
        UUID bottleId = UUID.randomUUID();
        when(roundRepository.findCurrentRoundOfMemberBottle(bottleId, "1001")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get("1001", bottleId))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void get_duringTheWritingPeriod_showsTheOwnText() {
        Round round = ownRound(NOW.plusSeconds(1), NOW.plusSeconds(86400));

        BottleDetailResponse response = service.get("1001", round.getBottle().getId());

        assertThat(response.state()).isEqualTo(BottleState.WRITING);
        assertThat(response.text()).isEqualTo("Dear future us");
        assertThat(response.createdByMe()).isTrue();
        assertThat(response.serverTime()).isEqualTo(NOW);
    }

    @Test
    void get_asAMemberWhoDidNotCreateTheBottle_isNotCreatedByMe() {
        AppUser lea = new AppUser("2002", "Lea Example", NOW);
        Bottle bottle = new Bottle("Team bottle", MIRA, NOW.minusSeconds(86400));
        Round round = new Round(bottle, 1, NOW.plusSeconds(1), NOW.plusSeconds(86400));
        when(roundRepository.findCurrentRoundOfMemberBottle(bottle.getId(), "2002")).thenReturn(Optional.of(round));
        when(entryRepository.findByRoundAndAuthor_GithubId(round, "2002")).thenReturn(Optional.empty());

        BottleDetailResponse response = service.get(lea.getGithubId(), bottle.getId());

        assertThat(response.createdByMe()).isFalse();
        assertThat(response.text()).isNull();
    }

    @Test
    void updateEntry_duringTheWritingPeriod_changesTheText() {
        Round round = ownRound(NOW.plusSeconds(1), NOW.plusSeconds(86400));
        Entry entry = entryRepository.findByRoundAndAuthor_GithubId(round, "1001").orElseThrow();

        BottleDetailResponse response = service.updateEntry("1001", round.getBottle().getId(), "New words", null,
                null);

        assertThat(response.text()).isEqualTo("New words");
        assertThat(response.serverTime()).isEqualTo(NOW);
        assertThat(entry.getText()).isEqualTo("New words");
        assertThat(entry.getUpdatedAt()).isEqualTo(NOW);
        verify(entryRepository).save(entry);
    }

    @Test
    void updateEntry_withoutAnEntryYet_createsOne() {
        Round round = ownRound(NOW.plusSeconds(1), NOW.plusSeconds(86400));
        when(entryRepository.findByRoundAndAuthor_GithubId(round, "1001")).thenReturn(Optional.empty());

        service.updateEntry("1001", round.getBottle().getId(), "First words", null, null);

        ArgumentCaptor<Entry> entry = ArgumentCaptor.forClass(Entry.class);
        verify(entryRepository, times(1)).save(entry.capture());
        assertThat(entry.getValue().getText()).isEqualTo("First words");
        assertThat(entry.getValue().getAuthor()).isSameAs(MIRA);
    }

    @Test
    void updateEntry_exactlyAtTheEndOfTheWritingPeriod_isAConflict() {
        Round round = ownRound(NOW, NOW.plusSeconds(86400));
        UUID bottleId = round.getBottle().getId();

        assertThatThrownBy(() -> service.updateEntry("1001", bottleId, "Too late", null, null))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(entryRepository, never()).save(any());
    }

    @Test
    void get_listsTheMembersAndWhoHasWritten_withoutTheirTexts() {
        AppUser lea = new AppUser("2002", "Lea Example", NOW);
        Round round = ownRound(NOW.plusSeconds(1), NOW.plusSeconds(86400));
        Bottle bottle = round.getBottle();
        when(bottleMemberRepository.findWithUserByBottle(bottle)).thenReturn(List.of(
                new BottleMember(bottle, MIRA, NOW.minusSeconds(86400)),
                new BottleMember(bottle, lea, NOW.minusSeconds(3600))));
        when(entryRepository.findAuthorIdsByRound(round)).thenReturn(Set.of(MIRA.getId()));

        BottleDetailResponse response = service.get("1001", bottle.getId());

        assertThat(response.members()).containsExactly(
                new MemberResponse("Mira Example", true, true),
                new MemberResponse("Lea Example", false, false));
        assertThat(response.text()).isEqualTo("Dear future us");
    }

    @Test
    void updateEntry_asNonMember_isNotFound() {
        UUID bottleId = UUID.randomUUID();
        when(roundRepository.findCurrentRoundOfMemberBottle(bottleId, "1001")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateEntry("1001", bottleId, "Hello", null, null))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(entryRepository, never()).save(any());
    }

    @Test
    void create_withGoals_savesThemStrippedAndInOrder() {
        service.create("1001", new CreateBottleRequest("Title", "Text", WritingPeriod.ONE_DAY,
                NOW.plus(Duration.ofDays(30)), List.of(" Run a marathon ", "Learn Spanish"), null));

        ArgumentCaptor<Entry> entry = ArgumentCaptor.forClass(Entry.class);
        verify(entryRepository).save(entry.capture());
        assertThat(entry.getValue().getGoals()).extracting(Goal::getPosition, Goal::getText)
                .containsExactly(tuple(1, "Run a marathon"), tuple(2, "Learn Spanish"));
    }

    @Test
    void get_duringTheWritingPeriod_showsTheOwnGoals() {
        Round round = ownRound(NOW.plusSeconds(1), NOW.plusSeconds(86400));
        ownEntry(round).replaceGoals(List.of("Run a marathon"));

        BottleDetailResponse response = service.get("1001", round.getBottle().getId());

        assertThat(response.goals()).containsExactly(new GoalResponse(1, "Run a marathon", null));
    }

    @Test
    void get_afterOpening_showsTheGoalsOfEveryEntry() {
        AppUser lea = new AppUser("2002", "Lea Example", NOW);
        Round round = ownRoundOpeningAt(NOW);
        Entry leaEntry = new Entry(round, lea, "Lea's words", NOW.minusSeconds(3600));
        leaEntry.replaceGoals(List.of("Visit Lisbon"));
        leaEntry.findGoal(1).orElseThrow().mark(true);
        when(entryRepository.findWithAuthorByRound(round)).thenReturn(List.of(leaEntry));

        BottleDetailResponse response = service.get("1001", round.getBottle().getId());

        assertThat(response.entries().getFirst().goals())
                .containsExactly(new GoalResponse(1, "Visit Lisbon", true));
    }

    @Test
    void updateEntry_withGoals_replacesThem() {
        Round round = ownRound(NOW.plusSeconds(1), NOW.plusSeconds(86400));
        Entry entry = ownEntry(round);
        entry.replaceGoals(List.of("Old goal", "Second goal"));

        BottleDetailResponse response = service.updateEntry("1001", round.getBottle().getId(), "Words",
                List.of(" New goal "), null);

        assertThat(entry.getGoals()).extracting(Goal::getText).containsExactly("New goal");
        assertThat(response.goals()).containsExactly(new GoalResponse(1, "New goal", null));
    }

    @Test
    void updateEntry_withoutGoals_keepsTheGoals() {
        Round round = ownRound(NOW.plusSeconds(1), NOW.plusSeconds(86400));
        Entry entry = ownEntry(round);
        entry.replaceGoals(List.of("Keep me"));

        service.updateEntry("1001", round.getBottle().getId(), "Words", null, null);

        assertThat(entry.getGoals()).extracting(Goal::getText).containsExactly("Keep me");
    }

    @Test
    void updateEntry_withAnEmptyList_removesTheGoals() {
        Round round = ownRound(NOW.plusSeconds(1), NOW.plusSeconds(86400));
        Entry entry = ownEntry(round);
        entry.replaceGoals(List.of("Remove me"));

        service.updateEntry("1001", round.getBottle().getId(), "Words", List.of(), null);

        assertThat(entry.getGoals()).isEmpty();
    }

    @Test
    void markGoal_afterOpening_marksTheOwnGoal() {
        Round round = ownRoundOpeningAt(NOW);
        Entry entry = ownEntry(round);
        entry.replaceGoals(List.of("Run a marathon", "Learn Spanish"));

        BottleDetailResponse response = service.markGoal("1001", round.getBottle().getId(), 2, false);

        assertThat(entry.findGoal(2).orElseThrow().getReached()).isFalse();
        assertThat(entry.findGoal(1).orElseThrow().getReached()).isNull();
        assertThat(response.goals()).containsExactly(
                new GoalResponse(1, "Run a marathon", null),
                new GoalResponse(2, "Learn Spanish", false));
        verify(entryRepository).save(entry);
    }

    @Test
    void markGoal_oneSecondBeforeOpening_isAConflict() {
        Round round = ownRoundOpeningAt(NOW.plusSeconds(1));
        UUID bottleId = round.getBottle().getId();

        assertThatThrownBy(() -> service.markGoal("1001", bottleId, 1, true))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(entryRepository, never()).save(any());
    }

    @Test
    void markGoal_withAnUnknownPosition_isNotFound() {
        Round round = ownRoundOpeningAt(NOW);
        ownEntry(round).replaceGoals(List.of("Only one"));
        UUID bottleId = round.getBottle().getId();

        assertThatThrownBy(() -> service.markGoal("1001", bottleId, 2, true))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void markGoal_withoutAnOwnEntry_isNotFound() {
        Round round = ownRoundOpeningAt(NOW);
        when(entryRepository.findByRoundAndAuthor_GithubId(round, "1001")).thenReturn(Optional.empty());
        UUID bottleId = round.getBottle().getId();

        assertThatThrownBy(() -> service.markGoal("1001", bottleId, 1, true))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void markGoal_asNonMember_isNotFound() {
        UUID bottleId = UUID.randomUUID();
        when(roundRepository.findCurrentRoundOfMemberBottle(bottleId, "1001")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.markGoal("1001", bottleId, 1, true))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void throwBack_afterOpening_startsTheNextRound() {
        Round first = ownRoundOpeningAt(NOW);
        Instant opensAt = Instant.parse("2030-01-01T00:00:00Z");

        BottleDetailResponse response = service.throwBack("1001", first.getBottle().getId(), WritingPeriod.ONE_WEEK,
                opensAt);

        ArgumentCaptor<Round> next = ArgumentCaptor.forClass(Round.class);
        verify(roundRepository).saveAndFlush(next.capture());
        assertThat(next.getValue().getNumber()).isEqualTo(2);
        assertThat(next.getValue().getBottle()).isSameAs(first.getBottle());
        assertThat(next.getValue().getWritingEndsAt()).isEqualTo(NOW.plus(Duration.ofDays(7)));
        assertThat(next.getValue().getOpensAt()).isEqualTo(opensAt);
        assertThat(response.round()).isEqualTo(2);
        assertThat(response.state()).isEqualTo(BottleState.WRITING);
        assertThat(response.text()).isNull();
        assertThat(response.entries()).isNull();
    }

    @Test
    void throwBack_oneSecondBeforeOpening_isAConflict() {
        Round round = ownRoundOpeningAt(NOW.plusSeconds(1));
        UUID bottleId = round.getBottle().getId();
        Instant opensAt = Instant.parse("2030-01-01T00:00:00Z");

        assertThatThrownBy(() -> service.throwBack("1001", bottleId, WritingPeriod.ONE_DAY, opensAt))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(roundRepository, never()).saveAndFlush(any());
    }

    @Test
    void throwBack_withOpeningDateAtTheEndOfTheNewWritingPeriod_isRejected() {
        Round round = ownRoundOpeningAt(NOW);
        UUID bottleId = round.getBottle().getId();
        Instant opensAt = NOW.plus(Duration.ofDays(1));

        assertThatThrownBy(() -> service.throwBack("1001", bottleId, WritingPeriod.ONE_DAY, opensAt))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessageContaining("after the end of the writing period");
        verify(roundRepository, never()).saveAndFlush(any());
    }

    @Test
    void throwBack_byAMemberWhoIsNotTheCreator_isNotFound() {
        UUID bottleId = UUID.randomUUID();
        Instant opensAt = Instant.parse("2030-01-01T00:00:00Z");
        when(roundRepository.findCurrentRoundOfOwnBottle(bottleId, "2002")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.throwBack("2002", bottleId, WritingPeriod.ONE_DAY, opensAt))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void throwBack_twiceAtTheSameMoment_isAConflictForTheSecond() {
        Round round = ownRoundOpeningAt(NOW);
        UUID bottleId = round.getBottle().getId();
        Instant opensAt = Instant.parse("2030-01-01T00:00:00Z");
        when(roundRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("round number"));

        assertThatThrownBy(() -> service.throwBack("1001", bottleId, WritingPeriod.ONE_DAY, opensAt))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void get_inTheSecondRound_showsTheEarlierRoundToAMemberOfIt() {
        Bottle bottle = new Bottle("Every year", MIRA, NOW.minusSeconds(30 * 86400L));
        Round first = new Round(bottle, 1, NOW.minusSeconds(20 * 86400L), NOW.minusSeconds(10 * 86400L));
        Round second = new Round(bottle, 2, NOW.plusSeconds(86400), NOW.plusSeconds(30 * 86400L));
        currentRound(second, NOW.minusSeconds(30 * 86400L));
        when(roundRepository.findByBottleAndNumberLessThanOrderByNumber(bottle, 2)).thenReturn(List.of(first));
        when(entryRepository.findWithAuthorByRound(first)).thenReturn(List.of(
                new Entry(first, MIRA, "Round one words", NOW.minusSeconds(25 * 86400L))));

        BottleDetailResponse response = service.get("1001", bottle.getId());

        assertThat(response.round()).isEqualTo(2);
        assertThat(response.state()).isEqualTo(BottleState.WRITING);
        assertThat(response.earlierRounds()).containsExactly(new RoundResponse(1, first.getWritingEndsAt(),
                first.getOpensAt(),
                List.of(new EntryResponse("Mira Example", true, "Round one words", List.of(), null))));
    }

    @Test
    void get_inTheSecondRound_hidesTheEarlierRoundFromSomeoneWhoJoinedAfterItWasSealed() {
        Bottle bottle = new Bottle("Every year", MIRA, NOW.minusSeconds(30 * 86400L));
        Round first = new Round(bottle, 1, NOW.minusSeconds(20 * 86400L), NOW.minusSeconds(10 * 86400L));
        Round second = new Round(bottle, 2, NOW.plusSeconds(86400), NOW.plusSeconds(30 * 86400L));
        currentRound(second, first.getWritingEndsAt());
        when(roundRepository.findByBottleAndNumberLessThanOrderByNumber(bottle, 2)).thenReturn(List.of(first));

        BottleDetailResponse response = service.get("1001", bottle.getId());

        assertThat(response.earlierRounds()).isEmpty();
        verify(entryRepository, never()).findWithAuthorByRound(first);
    }

    @Test
    void get_hidesAnEarlierRoundThatIsNotOpenedAtTheTimeOfTheClock() {
        // Possible in demo mode: the clock is reset to before the opening of a round that was thrown back.
        Bottle bottle = new Bottle("Every year", MIRA, NOW.minusSeconds(30 * 86400L));
        Round first = new Round(bottle, 1, NOW.minusSeconds(20 * 86400L), NOW.plusSeconds(86400));
        Round second = new Round(bottle, 2, NOW.plusSeconds(2 * 86400L), NOW.plusSeconds(30 * 86400L));
        currentRound(second, NOW.minusSeconds(30 * 86400L));
        when(roundRepository.findByBottleAndNumberLessThanOrderByNumber(bottle, 2)).thenReturn(List.of(first));

        BottleDetailResponse response = service.get("1001", bottle.getId());

        assertThat(response.earlierRounds()).isEmpty();
        verify(entryRepository, never()).findWithAuthorByRound(first);
    }

    @Test
    void get_inTheFirstRound_hasNoEarlierRounds() {
        Round round = ownRoundOpeningAt(NOW);

        assertThat(service.get("1001", round.getBottle().getId()).earlierRounds()).isEmpty();
        verify(roundRepository, never()).findByBottleAndNumberLessThanOrderByNumber(any(), anyInt());
    }

    /** Makes {@code round} the current round of a bottle that Mira joined at {@code joinedAt}. */
    private void currentRound(Round round, Instant joinedAt) {
        Bottle bottle = round.getBottle();
        when(roundRepository.findCurrentRoundOfMemberBottle(bottle.getId(), "1001")).thenReturn(Optional.of(round));
        when(bottleMemberRepository.findWithUserByBottle(bottle))
                .thenReturn(List.of(new BottleMember(bottle, MIRA, joinedAt)));
    }

    private Entry ownEntry(Round round) {
        return entryRepository.findByRoundAndAuthor_GithubId(round, "1001").orElseThrow();
    }

    private Round ownRoundOpeningAt(Instant opensAt) {
        return ownRound(NOW.minusSeconds(86400), opensAt);
    }

    private Round ownRound(Instant writingEndsAt, Instant opensAt) {
        Bottle bottle = new Bottle("Letter to myself", MIRA, NOW.minusSeconds(2 * 86400L));
        Round round = new Round(bottle, 1, writingEndsAt, opensAt);
        when(roundRepository.findCurrentRoundOfOwnBottle(bottle.getId(), "1001")).thenReturn(Optional.of(round));
        when(roundRepository.findCurrentRoundOfMemberBottle(bottle.getId(), "1001")).thenReturn(Optional.of(round));
        when(entryRepository.findByRoundAndAuthor_GithubId(round, "1001"))
                .thenReturn(Optional.of(new Entry(round, MIRA, "Dear future us", NOW.minusSeconds(86400))));
        return round;
    }
}

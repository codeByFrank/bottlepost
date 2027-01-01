package com.codebyfrank.bottlepost.service;

import com.codebyfrank.bottlepost.dto.BottleDetailResponse;
import com.codebyfrank.bottlepost.dto.BottleResponse;
import com.codebyfrank.bottlepost.dto.CreateBottleRequest;
import com.codebyfrank.bottlepost.dto.EntryResponse;
import com.codebyfrank.bottlepost.dto.GoalResponse;
import com.codebyfrank.bottlepost.dto.MemberResponse;
import com.codebyfrank.bottlepost.dto.MemoryLinkRequest;
import com.codebyfrank.bottlepost.dto.MemoryLinkResponse;
import com.codebyfrank.bottlepost.dto.RoundResponse;
import com.codebyfrank.bottlepost.exception.InvalidFieldException;
import com.codebyfrank.bottlepost.model.AppUser;
import com.codebyfrank.bottlepost.model.Bottle;
import com.codebyfrank.bottlepost.model.BottleMember;
import com.codebyfrank.bottlepost.model.BottleState;
import com.codebyfrank.bottlepost.model.Entry;
import com.codebyfrank.bottlepost.model.Goal;
import com.codebyfrank.bottlepost.model.Invitation;
import com.codebyfrank.bottlepost.model.Round;
import com.codebyfrank.bottlepost.model.WritingPeriod;
import com.codebyfrank.bottlepost.repository.AppUserRepository;
import com.codebyfrank.bottlepost.repository.BottleMemberRepository;
import com.codebyfrank.bottlepost.repository.BottleRepository;
import com.codebyfrank.bottlepost.repository.EntryRepository;
import com.codebyfrank.bottlepost.repository.InvitationRepository;
import com.codebyfrank.bottlepost.repository.RoundRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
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
        Instant writingEndsAt = writingEndsAt(now, request.writingPeriod(), request.opensAt());

        Bottle bottle = bottleRepository.save(new Bottle(request.title().strip(), creator, now));
        Round round = roundRepository.save(new Round(bottle, 1, writingEndsAt, request.opensAt()));
        Entry entry = new Entry(round, creator, request.text(), now);
        entry.replaceGoals(stripped(request.goals()));
        if (request.link() != null) {
            entry.changeMemoryLink(MemoryLinkReader.read(request.link()).orElse(null));
        }
        entryRepository.save(entry);
        bottleMemberRepository.save(new BottleMember(bottle, creator, now));
        invitationRepository.save(new Invitation(bottle, now));

        return BottleResponse.of(round, now);
    }

    @Transactional(readOnly = true)
    public List<BottleResponse> listMine(String githubId) {
        Instant now = Instant.now(clock);
        return roundRepository.findCurrentRoundsOfMember(githubId).stream()
                .map(round -> BottleResponse.of(round, now))
                .toList();
    }

    @Transactional(readOnly = true)
    public BottleDetailResponse get(String githubId, UUID bottleId) {
        Round round = findMemberCurrentRound(bottleId, githubId);
        Instant now = Instant.now(clock);
        BottleState state = round.stateAt(now);
        Entry ownEntry = null;
        if (state != BottleState.SEALED) {
            ownEntry = entryRepository.findByRoundAndAuthor_GithubId(round, githubId).orElse(null);
        }
        return toDetail(round, state, now, githubId, ownEntry);
    }

    @Transactional
    public BottleDetailResponse updateEntry(String githubId, UUID bottleId, String text, List<String> goals,
                                            MemoryLinkRequest link) {
        Round round = findMemberCurrentRound(bottleId, githubId);
        Instant now = Instant.now(clock);
        BottleState state = round.stateAt(now);
        if (state != BottleState.WRITING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The writing period is over. The entry can no longer be changed.");
        }
        Entry entry = entryRepository.findByRoundAndAuthor_GithubId(round, githubId)
                .orElseGet(() -> new Entry(round, findUser(githubId), text, now));
        entry.changeText(text, now);
        if (goals != null) {
            entry.replaceGoals(stripped(goals));
        }
        if (link != null) {
            entry.changeMemoryLink(MemoryLinkReader.read(link).orElse(null));
        }
        entryRepository.save(entry);
        return toDetail(round, state, now, githubId, entry);
    }

    /**
     * Throws an opened bottle back: the next round starts with a new writing period and a new opening date.
     * Only the creator can do this. The members stay; everyone writes a new entry.
     */
    @Transactional
    public BottleDetailResponse throwBack(String githubId, UUID bottleId, WritingPeriod writingPeriod,
                                          Instant opensAt) {
        Round current = roundRepository.findCurrentRoundOfOwnBottle(bottleId, githubId)
                .orElseThrow(BottleService::bottleNotFound);
        Instant now = Instant.now(clock);
        if (current.stateAt(now) != BottleState.OPENED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A bottle can only be thrown back once it is opened.");
        }
        Instant writingEndsAt = writingEndsAt(now, writingPeriod, opensAt);
        Round next;
        try {
            next = roundRepository.saveAndFlush(
                    new Round(current.getBottle(), current.getNumber() + 1, writingEndsAt, opensAt));
        } catch (DataIntegrityViolationException exception) {
            // Two requests at the same moment: the unique round number lets only one of them through.
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The bottle has just been thrown back.");
        }
        return toDetail(next, BottleState.WRITING, now, githubId, null);
    }

    private static Instant writingEndsAt(Instant now, WritingPeriod writingPeriod, Instant opensAt) {
        Instant writingEndsAt = now.plus(writingPeriod.getDuration());
        if (!opensAt.isAfter(writingEndsAt)) {
            throw new InvalidFieldException("opensAt", "The opening date must be after the end of the writing period.");
        }
        return writingEndsAt;
    }

    /** After opening, the author marks one of their own goals as reached or not. */
    @Transactional
    public BottleDetailResponse markGoal(String githubId, UUID bottleId, int position, boolean reached) {
        Round round = findMemberCurrentRound(bottleId, githubId);
        Instant now = Instant.now(clock);
        BottleState state = round.stateAt(now);
        if (state != BottleState.OPENED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Goals can only be marked once the bottle is opened.");
        }
        Entry entry = entryRepository.findByRoundAndAuthor_GithubId(round, githubId)
                .orElseThrow(BottleService::goalNotFound);
        Goal goal = entry.findGoal(position).orElseThrow(BottleService::goalNotFound);
        goal.mark(reached);
        entryRepository.save(entry);
        return toDetail(round, state, now, githubId, entry);
    }

    private static List<String> stripped(List<String> goals) {
        return goals == null ? List.of() : goals.stream().map(String::strip).toList();
    }

    private static ResponseStatusException goalNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Goal not found.");
    }

    private static List<GoalResponse> goalsOf(Entry entry) {
        return entry.getGoals().stream().map(GoalResponse::of).toList();
    }

    private static MemoryLinkResponse linkOf(Entry entry) {
        return entry.getMemoryLink().map(MemoryLinkResponse::of).orElse(null);
    }

    private AppUser findUser(String githubId) {
        return appUserRepository.findByGithubId(githubId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private Round findMemberCurrentRound(UUID bottleId, String githubId) {
        return roundRepository.findCurrentRoundOfMemberBottle(bottleId, githubId)
                .orElseThrow(BottleService::bottleNotFound);
    }

    private static ResponseStatusException bottleNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Bottle not found.");
    }

    private BottleDetailResponse toDetail(Round round, BottleState state, Instant now, String githubId,
                                          Entry ownEntry) {
        Bottle bottle = round.getBottle();
        boolean createdByMe = bottle.getCreator().getGithubId().equals(githubId);
        Set<UUID> authorIds = entryRepository.findAuthorIdsByRound(round);
        List<EntryResponse> entries = state == BottleState.OPENED ? entriesOf(round, githubId) : null;
        List<BottleMember> memberships = bottleMemberRepository.findWithUserByBottle(bottle);
        List<MemberResponse> members = memberships.stream()
                .map(member -> new MemberResponse(
                        member.getUser().getDisplayName(),
                        member.getUser().getGithubId().equals(githubId),
                        authorIds.contains(member.getUser().getId())))
                .toList();
        return new BottleDetailResponse(bottle.getId(), bottle.getTitle(), round.getNumber(),
                round.getWritingEndsAt(), round.getOpensAt(), state, now, createdByMe, members,
                ownEntry == null ? null : ownEntry.getText(),
                ownEntry == null ? null : goalsOf(ownEntry),
                ownEntry == null ? null : linkOf(ownEntry),
                entries,
                earlierRounds(round, now, githubId, memberships));
    }

    private List<EntryResponse> entriesOf(Round round, String githubId) {
        return entryRepository.findWithAuthorByRound(round).stream()
                .map(entry -> new EntryResponse(entry.getAuthor().getDisplayName(),
                        entry.getAuthor().getGithubId().equals(githubId), entry.getText(), goalsOf(entry),
                        linkOf(entry)))
                .toList();
    }

    /**
     * The rounds before the current one that the user may read: only rounds that are opened, and only those
     * the user was a member of before they were sealed. Someone who joins in round 2 does not read round 1.
     */
    private List<RoundResponse> earlierRounds(Round current, Instant now, String githubId,
                                              List<BottleMember> memberships) {
        if (current.getNumber() == 1) {
            return List.of();
        }
        Instant joinedAt = memberships.stream()
                .filter(member -> member.getUser().getGithubId().equals(githubId))
                .map(BottleMember::getJoinedAt)
                .findFirst()
                .orElse(null);
        if (joinedAt == null) {
            return List.of();
        }
        return roundRepository.findByBottleAndNumberLessThanOrderByNumber(current.getBottle(), current.getNumber())
                .stream()
                .filter(round -> round.stateAt(now) == BottleState.OPENED)
                .filter(round -> joinedAt.isBefore(round.getWritingEndsAt()))
                .map(round -> new RoundResponse(round.getNumber(), round.getWritingEndsAt(), round.getOpensAt(),
                        entriesOf(round, githubId)))
                .toList();
    }
}

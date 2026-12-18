package com.codebyfrank.bottlepost.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EntryTest {

    private static final Instant NOW = Instant.parse("2026-12-15T09:00:00Z");
    private static final AppUser MIRA = new AppUser("1001", "Mira Example", NOW);

    @Test
    void replaceGoals_numbersTheGoalsFromOne() {
        Entry entry = newEntry();

        entry.replaceGoals(List.of("Run a marathon", "Learn Spanish"));

        assertThat(entry.getGoals()).extracting(Goal::getPosition).containsExactly(1, 2);
        assertThat(entry.getGoals()).extracting(Goal::getText).containsExactly("Run a marathon", "Learn Spanish");
    }

    @Test
    void replaceGoals_changesExistingGoalsInPlace_andRemovesTheRest() {
        Entry entry = newEntry();
        entry.replaceGoals(List.of("One", "Two", "Three"));
        Goal first = entry.getGoals().getFirst();

        entry.replaceGoals(List.of("First"));

        assertThat(entry.getGoals()).containsExactly(first);
        assertThat(first.getText()).isEqualTo("First");
        assertThat(first.getPosition()).isEqualTo(1);
    }

    @Test
    void replaceGoals_resetsTheMark() {
        Entry entry = newEntry();
        entry.replaceGoals(List.of("One"));
        entry.findGoal(1).orElseThrow().mark(true);

        entry.replaceGoals(List.of("Changed"));

        assertThat(entry.findGoal(1).orElseThrow().getReached()).isNull();
    }

    @Test
    void findGoal_withUnknownPosition_isEmpty() {
        Entry entry = newEntry();
        entry.replaceGoals(List.of("One"));

        assertThat(entry.findGoal(2)).isEmpty();
    }

    private static Entry newEntry() {
        Bottle bottle = new Bottle("Letter to myself", MIRA, NOW);
        Round round = new Round(bottle, 1, NOW.plusSeconds(86400), NOW.plusSeconds(2 * 86400L));
        return new Entry(round, MIRA, "Dear future us", NOW);
    }
}

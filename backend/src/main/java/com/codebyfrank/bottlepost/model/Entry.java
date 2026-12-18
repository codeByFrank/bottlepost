package com.codebyfrank.bottlepost.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Entity
@Table(name = "entry")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Entry {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "round_id")
    private Round round;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id")
    private AppUser author;

    @Column(nullable = false)
    private String text;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "entry", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<Goal> goals = new ArrayList<>();

    public Entry(Round round, AppUser author, String text, Instant updatedAt) {
        this.id = UUID.randomUUID();
        this.round = round;
        this.author = author;
        this.text = text;
        this.updatedAt = updatedAt;
    }

    public void changeText(String text, Instant updatedAt) {
        this.text = text;
        this.updatedAt = updatedAt;
    }

    public List<Goal> getGoals() {
        return List.copyOf(goals);
    }

    /**
     * Replaces the goals with the given texts, in this order. Existing goals are changed in place and only the
     * end of the list grows or shrinks, so no two goals ever share a position, not even while saving.
     */
    public void replaceGoals(List<String> texts) {
        for (int index = 0; index < texts.size(); index++) {
            if (index < goals.size()) {
                goals.get(index).changeText(texts.get(index));
            } else {
                goals.add(new Goal(this, index + 1, texts.get(index)));
            }
        }
        while (goals.size() > texts.size()) {
            goals.removeLast();
        }
    }

    public Optional<Goal> findGoal(int position) {
        return goals.stream().filter(goal -> goal.getPosition() == position).findFirst();
    }
}

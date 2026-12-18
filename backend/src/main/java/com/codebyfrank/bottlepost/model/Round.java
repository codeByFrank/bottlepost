package com.codebyfrank.bottlepost.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "round")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Round {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bottle_id")
    private Bottle bottle;

    @Column(nullable = false)
    private int number;

    @Column(name = "writing_ends_at", nullable = false)
    private Instant writingEndsAt;

    @Column(name = "opens_at", nullable = false)
    private Instant opensAt;

    public Round(Bottle bottle, int number, Instant writingEndsAt, Instant opensAt) {
        this.id = UUID.randomUUID();
        this.bottle = bottle;
        this.number = number;
        this.writingEndsAt = writingEndsAt;
        this.opensAt = opensAt;
    }

    public BottleState stateAt(Instant now) {
        if (now.isBefore(writingEndsAt)) {
            return BottleState.WRITING;
        }
        return now.isBefore(opensAt) ? BottleState.SEALED : BottleState.OPENED;
    }
}
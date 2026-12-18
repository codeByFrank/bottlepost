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
@Table(name = "bottle_member")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BottleMember {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bottle_id")
    private Bottle bottle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt;

    public BottleMember(Bottle bottle, AppUser user, Instant joinedAt) {
        this.id = UUID.randomUUID();
        this.bottle = bottle;
        this.user = user;
        this.joinedAt = joinedAt;
    }
}

package com.codebyfrank.bottlepost.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "invitation")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Invitation {

    @Id
    private String code;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bottle_id")
    private Bottle bottle;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Invitation(Bottle bottle, Instant createdAt) {
        // UUID.randomUUID() uses a cryptographically strong random generator: 122 random bits, not guessable.
        this.code = UUID.randomUUID().toString().replace("-", "");
        this.bottle = bottle;
        this.createdAt = createdAt;
    }
}

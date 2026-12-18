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
@Table(name = "bottle")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Bottle {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String title;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "creator_id")
    private AppUser creator;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Bottle(String title, AppUser creator, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.title = title;
        this.creator = creator;
        this.createdAt = createdAt;
    }
}
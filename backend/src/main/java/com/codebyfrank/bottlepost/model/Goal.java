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

import java.util.UUID;

/** A goal in an entry, for example "finish my project". After opening, the author marks it as reached or not. */
@Entity
@Table(name = "goal")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Goal {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entry_id")
    private Entry entry;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private String text;

    /** {@code null} until the author has marked the goal. */
    private Boolean reached;

    Goal(Entry entry, int position, String text) {
        this.id = UUID.randomUUID();
        this.entry = entry;
        this.position = position;
        this.text = text;
    }

    void changeText(String text) {
        this.text = text;
        this.reached = null;
    }

    public void mark(boolean reached) {
        this.reached = reached;
    }
}

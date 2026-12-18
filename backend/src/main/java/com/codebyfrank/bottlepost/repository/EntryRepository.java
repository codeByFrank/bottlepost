package com.codebyfrank.bottlepost.repository;

import com.codebyfrank.bottlepost.model.Entry;
import com.codebyfrank.bottlepost.model.Round;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface EntryRepository extends JpaRepository<Entry, UUID> {

    Optional<Entry> findByRoundAndAuthor_GithubId(Round round, String githubId);

    /** All entries of a round with their authors and goals. Only for an opened round. */
    @Query("""
            SELECT DISTINCT e FROM Entry e
            JOIN FETCH e.author
            LEFT JOIN FETCH e.goals
            WHERE e.round = :round
            ORDER BY e.updatedAt
            """)
    List<Entry> findWithAuthorByRound(@Param("round") Round round);

    /** Only the ids of the authors, never the texts: enough to show who has already written. */
    @Query("SELECT e.author.id FROM Entry e WHERE e.round = :round")
    Set<UUID> findAuthorIdsByRound(@Param("round") Round round);
}

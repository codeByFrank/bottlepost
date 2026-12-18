package com.codebyfrank.bottlepost.repository;

import com.codebyfrank.bottlepost.model.Bottle;
import com.codebyfrank.bottlepost.model.Round;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** The current round of a bottle is the one with the highest number; it decides the bottle's state. */
public interface RoundRepository extends JpaRepository<Round, UUID> {

    @Query("""
            SELECT r FROM Round r
            JOIN FETCH r.bottle b
            WHERE r.number = (SELECT MAX(r2.number) FROM Round r2 WHERE r2.bottle = b)
              AND EXISTS (SELECT m FROM BottleMember m WHERE m.bottle = b AND m.user.githubId = :githubId)
            ORDER BY r.opensAt
            """)
    List<Round> findCurrentRoundsOfMember(@Param("githubId") String githubId);

    @Query("""
            SELECT r FROM Round r
            JOIN FETCH r.bottle b
            WHERE b.id = :bottleId
              AND r.number = (SELECT MAX(r2.number) FROM Round r2 WHERE r2.bottle = b)
              AND EXISTS (SELECT m FROM BottleMember m WHERE m.bottle = b AND m.user.githubId = :githubId)
            """)
    Optional<Round> findCurrentRoundOfMemberBottle(@Param("bottleId") UUID bottleId,
                                                   @Param("githubId") String githubId);

    @Query("""
            SELECT r FROM Round r
            JOIN FETCH r.bottle b
            WHERE b.id = :bottleId AND b.creator.githubId = :githubId
              AND r.number = (SELECT MAX(r2.number) FROM Round r2 WHERE r2.bottle = b)
            """)
    Optional<Round> findCurrentRoundOfOwnBottle(@Param("bottleId") UUID bottleId, @Param("githubId") String githubId);

    Optional<Round> findFirstByBottleOrderByNumberDesc(Bottle bottle);

    List<Round> findByBottleAndNumberLessThanOrderByNumber(Bottle bottle, int number);
}

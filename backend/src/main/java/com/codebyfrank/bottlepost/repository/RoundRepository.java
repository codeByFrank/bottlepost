package com.codebyfrank.bottlepost.repository;

import com.codebyfrank.bottlepost.model.Bottle;
import com.codebyfrank.bottlepost.model.Round;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoundRepository extends JpaRepository<Round, UUID> {

    @Query("""
            SELECT r FROM Round r
            JOIN FETCH r.bottle b
            WHERE r.number = 1
              AND EXISTS (SELECT m FROM BottleMember m WHERE m.bottle = b AND m.user.githubId = :githubId)
            ORDER BY r.opensAt
            """)
    List<Round> findFirstRoundsOfMember(@Param("githubId") String githubId);

    @Query("""
            SELECT r FROM Round r
            JOIN FETCH r.bottle b
            WHERE b.id = :bottleId AND r.number = 1
              AND EXISTS (SELECT m FROM BottleMember m WHERE m.bottle = b AND m.user.githubId = :githubId)
            """)
    Optional<Round> findFirstRoundOfMemberBottle(@Param("bottleId") UUID bottleId, @Param("githubId") String githubId);

    @Query("""
            SELECT r FROM Round r
            JOIN FETCH r.bottle b
            WHERE b.id = :bottleId AND b.creator.githubId = :githubId AND r.number = 1
            """)
    Optional<Round> findFirstRoundOfOwnBottle(@Param("bottleId") UUID bottleId, @Param("githubId") String githubId);

    Optional<Round> findByBottleAndNumber(Bottle bottle, int number);
}

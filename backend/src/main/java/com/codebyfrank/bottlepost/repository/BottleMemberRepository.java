package com.codebyfrank.bottlepost.repository;

import com.codebyfrank.bottlepost.model.Bottle;
import com.codebyfrank.bottlepost.model.BottleMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface BottleMemberRepository extends JpaRepository<BottleMember, UUID> {

    boolean existsByBottleAndUser_GithubId(Bottle bottle, String githubId);

    @Query("""
            SELECT m FROM BottleMember m
            JOIN FETCH m.user
            WHERE m.bottle = :bottle
            ORDER BY m.joinedAt
            """)
    List<BottleMember> findWithUserByBottle(@Param("bottle") Bottle bottle);
}

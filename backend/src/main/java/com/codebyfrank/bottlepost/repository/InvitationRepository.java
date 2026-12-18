package com.codebyfrank.bottlepost.repository;

import com.codebyfrank.bottlepost.model.Bottle;
import com.codebyfrank.bottlepost.model.Invitation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InvitationRepository extends JpaRepository<Invitation, String> {

    Optional<Invitation> findByBottle(Bottle bottle);

    @Query("""
            SELECT i FROM Invitation i
            JOIN FETCH i.bottle
            WHERE i.code = :code
            """)
    Optional<Invitation> findWithBottleByCode(@Param("code") String code);
}

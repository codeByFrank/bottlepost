package com.codebyfrank.bottlepost.repository;

import com.codebyfrank.bottlepost.model.Bottle;
import com.codebyfrank.bottlepost.model.BottleMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BottleMemberRepository extends JpaRepository<BottleMember, UUID> {

    boolean existsByBottleAndUser_GithubId(Bottle bottle, String githubId);
}

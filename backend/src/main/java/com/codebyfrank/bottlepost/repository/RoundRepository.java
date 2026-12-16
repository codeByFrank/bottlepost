package com.codebyfrank.bottlepost.repository;

import com.codebyfrank.bottlepost.model.Round;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RoundRepository extends JpaRepository<Round, UUID> {
}
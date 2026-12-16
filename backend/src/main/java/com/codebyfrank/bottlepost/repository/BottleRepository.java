package com.codebyfrank.bottlepost.repository;

import com.codebyfrank.bottlepost.model.Bottle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BottleRepository extends JpaRepository<Bottle, UUID> {
}
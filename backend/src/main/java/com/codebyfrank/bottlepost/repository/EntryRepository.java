package com.codebyfrank.bottlepost.repository;

import com.codebyfrank.bottlepost.model.Entry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EntryRepository extends JpaRepository<Entry, UUID> {
}
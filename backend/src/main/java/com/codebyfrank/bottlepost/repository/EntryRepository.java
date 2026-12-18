package com.codebyfrank.bottlepost.repository;

import com.codebyfrank.bottlepost.model.Entry;
import com.codebyfrank.bottlepost.model.Round;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EntryRepository extends JpaRepository<Entry, UUID> {

    Optional<Entry> findByRoundAndAuthor_GithubId(Round round, String githubId);
}

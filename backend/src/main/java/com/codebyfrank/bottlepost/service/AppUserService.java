package com.codebyfrank.bottlepost.service;

import com.codebyfrank.bottlepost.dto.MeResponse;
import com.codebyfrank.bottlepost.model.AppUser;
import com.codebyfrank.bottlepost.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AppUserService {

    private final AppUserRepository appUserRepository;
    private final Clock clock;

    @Transactional
    public AppUser registerOrUpdate(String githubId, String displayName) {
        return appUserRepository.findByGithubId(githubId)
                .map(user -> {
                    user.changeDisplayName(displayName);
                    return user;
                })
                .orElseGet(() -> appUserRepository.save(
                        new AppUser(githubId, displayName, Instant.now(clock))));
    }

    @Transactional(readOnly = true)
    public MeResponse getMe(String githubId) {
        return appUserRepository.findByGithubId(githubId)
                .map(user -> new MeResponse(user.getDisplayName()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
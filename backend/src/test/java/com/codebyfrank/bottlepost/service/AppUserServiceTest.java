package com.codebyfrank.bottlepost.service;

import com.codebyfrank.bottlepost.model.AppUser;
import com.codebyfrank.bottlepost.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AppUserServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-15T09:00:00Z");

    private final AppUserRepository repository = mock(AppUserRepository.class);
    private final AppUserService service = new AppUserService(repository, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void registerOrUpdate_newUser_isSavedWithCurrentTime() {
        when(repository.findByGithubId("1001")).thenReturn(Optional.empty());
        when(repository.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AppUser user = service.registerOrUpdate("1001", "Mira Example");

        assertThat(user.getGithubId()).isEqualTo("1001");
        assertThat(user.getDisplayName()).isEqualTo("Mira Example");
        assertThat(user.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void registerOrUpdate_knownUser_updatesNameWithoutNewRow() {
        AppUser existing = new AppUser("1001", "Old Name", Instant.parse("2026-12-01T10:00:00Z"));
        when(repository.findByGithubId("1001")).thenReturn(Optional.of(existing));

        AppUser user = service.registerOrUpdate("1001", "New Name");

        assertThat(user.getDisplayName()).isEqualTo("New Name");
        verify(repository, never()).save(any());
    }

    @Test
    void getMe_unknownUser_throws() {
        when(repository.findByGithubId("9999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMe("9999"))
                .isInstanceOf(ResponseStatusException.class);
    }
}
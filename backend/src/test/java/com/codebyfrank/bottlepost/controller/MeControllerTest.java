package com.codebyfrank.bottlepost.controller;

import com.codebyfrank.bottlepost.TestcontainersConfiguration;
import com.codebyfrank.bottlepost.model.AppUser;
import com.codebyfrank.bottlepost.repository.AppUserRepository;
import com.codebyfrank.bottlepost.repository.BottleMemberRepository;
import com.codebyfrank.bottlepost.repository.BottleRepository;
import com.codebyfrank.bottlepost.repository.EntryRepository;
import com.codebyfrank.bottlepost.repository.InvitationRepository;
import com.codebyfrank.bottlepost.repository.RoundRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureMockMvc
class MeControllerTest {

    private static final String GITHUB_ID = "1001";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private InvitationRepository invitationRepository;

    @Autowired
    private BottleMemberRepository bottleMemberRepository;

    @Autowired
    private EntryRepository entryRepository;

    @Autowired
    private RoundRepository roundRepository;

    @Autowired
    private BottleRepository bottleRepository;

    // Other test classes share this database and may leave bottles behind, so everything that
    // points at a user is deleted first; the order of the test classes must not matter.
    @BeforeEach
    void setUp() {
        invitationRepository.deleteAll();
        bottleMemberRepository.deleteAll();
        entryRepository.deleteAll();
        roundRepository.deleteAll();
        bottleRepository.deleteAll();
        appUserRepository.deleteAll();
    }

    @Test
    void me_withoutLogin_returns401() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void me_withLogin_returnsDisplayName() throws Exception {
        appUserRepository.save(new AppUser(GITHUB_ID, "Mira Example", Instant.parse("2026-12-01T10:00:00Z")));

        mockMvc.perform(get("/api/me").with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Mira Example"));
    }

    @Test
    void logout_withCsrfToken_returns204() throws Exception {
        mockMvc.perform(post("/logout").with(oauth2Login().oauth2User(gitHubUser())).with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    void logout_withoutCsrfToken_isForbidden() throws Exception {
        mockMvc.perform(post("/logout").with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isForbidden());
    }

    private static OAuth2User gitHubUser() {
        return new DefaultOAuth2User(
                AuthorityUtils.createAuthorityList("OAUTH2_USER"),
                Map.of("id", GITHUB_ID, "login", "mira-example"),
                "id");
    }
}
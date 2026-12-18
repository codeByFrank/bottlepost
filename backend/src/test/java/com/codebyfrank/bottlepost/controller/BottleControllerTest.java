package com.codebyfrank.bottlepost.controller;

import com.codebyfrank.bottlepost.TestcontainersConfiguration;
import com.codebyfrank.bottlepost.model.AppUser;
import com.codebyfrank.bottlepost.repository.AppUserRepository;
import com.codebyfrank.bottlepost.repository.BottleRepository;
import com.codebyfrank.bottlepost.repository.EntryRepository;
import com.codebyfrank.bottlepost.repository.RoundRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureMockMvc
class BottleControllerTest {

    private static final String GITHUB_ID = "1001";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private BottleRepository bottleRepository;

    @Autowired
    private RoundRepository roundRepository;

    @Autowired
    private EntryRepository entryRepository;

    @BeforeEach
    void setUp() {
        entryRepository.deleteAll();
        roundRepository.deleteAll();
        bottleRepository.deleteAll();
        appUserRepository.deleteAll();
        appUserRepository.save(new AppUser(GITHUB_ID, "Mira Example", Instant.parse("2026-12-01T10:00:00Z")));
    }

    @Test
    void create_withValidInput_returns201WithoutText() throws Exception {
        mockMvc.perform(post("/api/bottles").with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Us in four years", "text": "Dear future us", "opensAt": "2030-01-01T00:00:00Z"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.title").value("Us in four years"))
                .andExpect(jsonPath("$.opensAt").value("2030-01-01T00:00:00Z"))
                .andExpect(jsonPath("$.state").value("SEALED"))
                .andExpect(jsonPath("$.text").doesNotExist());

        assertThat(bottleRepository.count()).isEqualTo(1);
        assertThat(roundRepository.count()).isEqualTo(1);
        assertThat(entryRepository.count()).isEqualTo(1);
    }

    @Test
    void create_withBlankTitleAndMissingDate_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/bottles").with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": " ", "text": "Dear future us"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.opensAt").exists());

        assertThat(bottleRepository.count()).isZero();
    }

    @Test
    void create_withOpeningDateInThePast_returns400() throws Exception {
        mockMvc.perform(post("/api/bottles").with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Too late", "text": "Text", "opensAt": "2020-01-01T00:00:00Z"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.opensAt").value("The opening date must be in the future."));
    }

    @Test
    void create_withoutLogin_returns401() throws Exception {
        mockMvc.perform(post("/api/bottles").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Title", "text": "Text", "opensAt": "2030-01-01T00:00:00Z"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    private static OAuth2User gitHubUser() {
        return new DefaultOAuth2User(
                AuthorityUtils.createAuthorityList("OAUTH2_USER"),
                Map.of("id", GITHUB_ID, "login", "mira-example"),
                "id");
    }
}
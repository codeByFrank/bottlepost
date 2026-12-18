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
import com.codebyfrank.bottlepost.model.Bottle;
import com.codebyfrank.bottlepost.model.Entry;
import com.codebyfrank.bottlepost.model.Round;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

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

    private AppUser mira;

    @BeforeEach
    void setUp() {
        entryRepository.deleteAll();
        roundRepository.deleteAll();
        bottleRepository.deleteAll();
        appUserRepository.deleteAll();
        mira = appUserRepository.save(new AppUser(GITHUB_ID, "Mira Example", Instant.parse("2026-12-01T10:00:00Z")));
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

    @Test
    void listMine_returnsOnlyOwnBottles_sortedByOpeningDate_withoutText() throws Exception {
        AppUser lea = appUserRepository.save(new AppUser("2002", "Lea Example", Instant.parse("2026-12-01T10:00:00Z")));
        saveBottle(mira, "Later", "2031-01-01T00:00:00Z");
        saveBottle(mira, "Already open", "2025-06-01T00:00:00Z");
        saveBottle(lea, "Not mine", "2030-01-01T00:00:00Z");

        mockMvc.perform(get("/api/bottles").with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Already open"))
                .andExpect(jsonPath("$[0].state").value("OPENED"))
                .andExpect(jsonPath("$[1].title").value("Later"))
                .andExpect(jsonPath("$[1].state").value("SEALED"))
                .andExpect(jsonPath("$[0].text").doesNotExist())
                .andExpect(jsonPath("$[1].text").doesNotExist());
    }

    @Test
    void listMine_withoutBottles_returnsEmptyList() throws Exception {
        mockMvc.perform(get("/api/bottles").with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listMine_withoutLogin_returns401() throws Exception {
        mockMvc.perform(get("/api/bottles"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void get_sealedBottle_hasNoTextFieldAtAll() throws Exception {
        Bottle bottle = saveBottle(mira, "Sealed", "2031-01-01T00:00:00Z");

        mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(bottle.getId().toString()))
                .andExpect(jsonPath("$.title").value("Sealed"))
                .andExpect(jsonPath("$.opensAt").value("2031-01-01T00:00:00Z"))
                .andExpect(jsonPath("$.state").value("SEALED"))
                .andExpect(jsonPath("$.text").doesNotExist());
    }

    @Test
    void get_openedBottle_containsTheText() throws Exception {
        Bottle bottle = saveBottle(mira, "Opened", "2025-06-01T00:00:00Z");

        mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("OPENED"))
                .andExpect(jsonPath("$.text").value("Secret text of Opened"));
    }

    @Test
    void get_bottleOfAnotherUser_returns404WithoutText() throws Exception {
        AppUser lea = appUserRepository.save(new AppUser("2002", "Lea Example", Instant.parse("2026-12-01T10:00:00Z")));
        Bottle bottle = saveBottle(lea, "Lea's opened bottle", "2025-06-01T00:00:00Z");

        mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.text").doesNotExist())
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Bottle not found."));
    }

    @Test
    void get_unknownBottle_returns404() throws Exception {
        mockMvc.perform(get("/api/bottles/{id}", UUID.randomUUID()).with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isNotFound());
    }

    @Test
    void get_withoutLogin_returns401() throws Exception {
        mockMvc.perform(get("/api/bottles/{id}", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    private Bottle saveBottle(AppUser creator, String title, String opensAt) {
        Instant createdAt = Instant.parse("2024-01-01T00:00:00Z");
        Bottle bottle = bottleRepository.save(new Bottle(title, creator, createdAt));
        Round round = roundRepository.save(new Round(bottle, 1, createdAt, Instant.parse(opensAt)));
        entryRepository.save(new Entry(round, creator, "Secret text of " + title, createdAt));
        return bottle;
    }

    private static OAuth2User gitHubUser() {
        return new DefaultOAuth2User(
                AuthorityUtils.createAuthorityList("OAUTH2_USER"),
                Map.of("id", GITHUB_ID, "login", "mira-example"),
                "id");
    }
}
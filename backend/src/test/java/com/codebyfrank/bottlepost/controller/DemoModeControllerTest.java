package com.codebyfrank.bottlepost.controller;

import com.codebyfrank.bottlepost.TestcontainersConfiguration;
import com.codebyfrank.bottlepost.model.AppUser;
import com.codebyfrank.bottlepost.model.Bottle;
import com.codebyfrank.bottlepost.model.BottleMember;
import com.codebyfrank.bottlepost.model.Entry;
import com.codebyfrank.bottlepost.model.Invitation;
import com.codebyfrank.bottlepost.model.Round;
import com.codebyfrank.bottlepost.repository.AppUserRepository;
import com.codebyfrank.bottlepost.repository.BottleMemberRepository;
import com.codebyfrank.bottlepost.repository.BottleRepository;
import com.codebyfrank.bottlepost.repository.EntryRepository;
import com.codebyfrank.bottlepost.repository.InvitationRepository;
import com.codebyfrank.bottlepost.repository.RoundRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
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

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** With demo mode on, moving the clock forward changes the state of every bottle. */
@SpringBootTest(properties = "bottlepost.demo-mode=true")
@Import(TestcontainersConfiguration.class)
@AutoConfigureMockMvc
class DemoModeControllerTest {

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

    @Autowired
    private BottleMemberRepository bottleMemberRepository;

    @Autowired
    private InvitationRepository invitationRepository;

    private Bottle bottle;

    @BeforeEach
    void setUp() throws Exception {
        invitationRepository.deleteAll();
        bottleMemberRepository.deleteAll();
        entryRepository.deleteAll();
        roundRepository.deleteAll();
        bottleRepository.deleteAll();
        appUserRepository.deleteAll();

        Instant now = Instant.now();
        AppUser mira = appUserRepository.save(new AppUser("1001", "Mira Example", now));
        bottle = bottleRepository.save(new Bottle("Demo bottle", mira, now));
        Round round = roundRepository.save(new Round(bottle, 1, now.plus(Duration.ofHours(12)),
                now.plus(Duration.ofDays(3))));
        entryRepository.save(new Entry(round, mira, "Hello future", now));
        bottleMemberRepository.save(new BottleMember(bottle, mira, now));
        invitationRepository.save(new Invitation(bottle, now));
    }

    @AfterEach
    void resetClock() throws Exception {
        mockMvc.perform(post("/api/demo/reset").with(oauth2Login().oauth2User(mira())).with(csrf()));
    }

    @Test
    void movingTheClock_sealsAndOpensTheBottle_andResetGoesBack() throws Exception {
        expectState("WRITING");

        mockMvc.perform(post("/api/demo/forward").with(oauth2Login().oauth2User(mira())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"step": "ONE_DAY"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.offsetSeconds").value(86_400));
        expectState("SEALED");

        mockMvc.perform(post("/api/demo/forward").with(oauth2Login().oauth2User(mira())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"step": "ONE_WEEK"}
                                """))
                .andExpect(jsonPath("$.offsetSeconds").value(8 * 86_400));
        expectState("OPENED");

        mockMvc.perform(get("/api/demo").with(oauth2Login().oauth2User(mira())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.offsetSeconds").value(8 * 86_400));

        mockMvc.perform(post("/api/demo/reset").with(oauth2Login().oauth2User(mira())).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.offsetSeconds").value(0));
        expectState("WRITING");
    }

    @Test
    void movingTheClock_alsoMovesTheServerTimeOfTheBottle() throws Exception {
        Instant before = Instant.now();

        mockMvc.perform(post("/api/demo/forward").with(oauth2Login().oauth2User(mira())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"step": "ONE_WEEK"}
                                """))
                .andExpect(status().isOk());
        String body = mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(mira())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Instant serverTime = Instant.parse(JsonPath.read(body, "$.serverTime"));
        assertThat(serverTime).isAfterOrEqualTo(before.plus(Duration.ofDays(7)));
    }

    @Test
    void moveForward_withUnknownStep_returns400() throws Exception {
        mockMvc.perform(post("/api/demo/forward").with(oauth2Login().oauth2User(mira())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.step").value("Please choose a step."));
    }

    @Test
    void moveForward_withoutLogin_returns401() throws Exception {
        mockMvc.perform(post("/api/demo/forward").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"step": "ONE_DAY"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    private void expectState(String state) throws Exception {
        mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(mira())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value(state));
    }

    private static OAuth2User mira() {
        return new DefaultOAuth2User(
                AuthorityUtils.createAuthorityList("OAUTH2_USER"),
                Map.of("id", "1001", "login", "mira-example"),
                "id");
    }
}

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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureMockMvc
class InvitationControllerTest {

    private static final Instant CREATED_AT = Instant.parse("2024-01-01T00:00:00Z");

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

    private AppUser mira;

    @BeforeEach
    void setUp() {
        invitationRepository.deleteAll();
        bottleMemberRepository.deleteAll();
        entryRepository.deleteAll();
        roundRepository.deleteAll();
        bottleRepository.deleteAll();
        appUserRepository.deleteAll();
        mira = appUserRepository.save(new AppUser("1001", "Mira Example", CREATED_AT));
        appUserRepository.save(new AppUser("2002", "Lea Example", CREATED_AT));
    }

    @Test
    void getInvite_asCreator_returnsTheCode() throws Exception {
        Invitation invitation = saveBottle("Team bottle", "2030-01-01T00:00:00Z");

        mockMvc.perform(get("/api/bottles/{id}/invite", invitation.getBottle().getId())
                        .with(oauth2Login().oauth2User(user("1001"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(invitation.getCode()));
    }

    @Test
    void getInvite_asSomeoneElse_returns404() throws Exception {
        Invitation invitation = saveBottle("Team bottle", "2030-01-01T00:00:00Z");

        mockMvc.perform(get("/api/bottles/{id}/invite", invitation.getBottle().getId())
                        .with(oauth2Login().oauth2User(user("2002"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").doesNotExist());
    }

    @Test
    void join_duringTheWritingPeriod_makesMeAMemberWhoSeesTheBottle() throws Exception {
        Invitation invitation = saveBottle("Team bottle", "2030-01-01T00:00:00Z");

        mockMvc.perform(joinRequest(invitation.getCode())
                        .with(oauth2Login().oauth2User(user("2002"))).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Team bottle"))
                .andExpect(jsonPath("$.state").value("WRITING"));

        mockMvc.perform(get("/api/bottles").with(oauth2Login().oauth2User(user("2002"))))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Team bottle"));

        mockMvc.perform(get("/api/bottles/{id}", invitation.getBottle().getId())
                        .with(oauth2Login().oauth2User(user("2002"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdByMe").value(false))
                .andExpect(jsonPath("$.text").doesNotExist());
    }

    @Test
    void join_twice_addsTheMemberOnlyOnce() throws Exception {
        Invitation invitation = saveBottle("Team bottle", "2030-01-01T00:00:00Z");

        for (int attempt = 0; attempt < 2; attempt++) {
            mockMvc.perform(joinRequest(invitation.getCode())
                            .with(oauth2Login().oauth2User(user("2002"))).with(csrf()))
                    .andExpect(status().isOk());
        }

        assertThat(bottleMemberRepository.count()).isEqualTo(2);
    }

    @Test
    void join_afterTheWritingPeriod_returns409() throws Exception {
        Invitation invitation = saveBottle("Sealed bottle", "2025-01-01T00:00:00Z");

        mockMvc.perform(joinRequest(invitation.getCode())
                        .with(oauth2Login().oauth2User(user("2002"))).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("The writing period is over. Nobody can join this bottle anymore."));

        assertThat(bottleMemberRepository.count()).isEqualTo(1);
    }

    @Test
    void join_withUnknownCode_returns404() throws Exception {
        mockMvc.perform(joinRequest("0123456789abcdef0123456789abcdef")
                        .with(oauth2Login().oauth2User(user("2002"))).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void join_withMalformedCode_returns400() throws Exception {
        mockMvc.perform(joinRequest("..")
                        .with(oauth2Login().oauth2User(user("2002"))).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.code").value("The invite code is not valid."));
    }

    @Test
    void join_withoutLogin_returns401() throws Exception {
        Invitation invitation = saveBottle("Team bottle", "2030-01-01T00:00:00Z");

        mockMvc.perform(joinRequest(invitation.getCode()).with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void join_withoutCsrfToken_isRejected() throws Exception {
        Invitation invitation = saveBottle("Team bottle", "2030-01-01T00:00:00Z");

        mockMvc.perform(joinRequest(invitation.getCode())
                        .with(oauth2Login().oauth2User(user("2002"))))
                .andExpect(status().isForbidden());

        assertThat(bottleMemberRepository.count()).isEqualTo(1);
    }

    private Invitation saveBottle(String title, String writingEndsAt) {
        Bottle bottle = bottleRepository.save(new Bottle(title, mira, CREATED_AT));
        Round round = roundRepository.save(new Round(bottle, 1, Instant.parse(writingEndsAt),
                Instant.parse("2031-01-01T00:00:00Z")));
        entryRepository.save(new Entry(round, mira, "Mira's secret", CREATED_AT));
        bottleMemberRepository.save(new BottleMember(bottle, mira, CREATED_AT));
        return invitationRepository.save(new Invitation(bottle, CREATED_AT));
    }

    private static MockHttpServletRequestBuilder joinRequest(String code) {
        return post("/api/invites")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\": \"" + code + "\"}");
    }

    private static OAuth2User user(String githubId) {
        return new DefaultOAuth2User(
                AuthorityUtils.createAuthorityList("OAUTH2_USER"),
                Map.of("id", githubId, "login", "user-" + githubId),
                "id");
    }
}

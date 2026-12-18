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
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.web.servlet.MockMvc;
import com.codebyfrank.bottlepost.model.Bottle;
import com.codebyfrank.bottlepost.model.BottleMember;
import com.codebyfrank.bottlepost.model.Invitation;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
        mira = appUserRepository.save(new AppUser(GITHUB_ID, "Mira Example", Instant.parse("2026-12-01T10:00:00Z")));
    }

    @Test
    void create_withValidInput_returns201OpenForWritingWithoutText() throws Exception {
        mockMvc.perform(post("/api/bottles").with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Us in four years", "text": "Dear future us", "writingPeriod": "ONE_WEEK", "opensAt": "2030-01-01T00:00:00Z"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.title").value("Us in four years"))
                .andExpect(jsonPath("$.opensAt").value("2030-01-01T00:00:00Z"))
                .andExpect(jsonPath("$.writingEndsAt").exists())
                .andExpect(jsonPath("$.state").value("WRITING"))
                .andExpect(jsonPath("$.text").doesNotExist());

        assertThat(bottleRepository.count()).isEqualTo(1);
        assertThat(roundRepository.count()).isEqualTo(1);
        assertThat(entryRepository.count()).isEqualTo(1);
        assertThat(bottleMemberRepository.count()).isEqualTo(1);
        assertThat(invitationRepository.count()).isEqualTo(1);
    }

    @Test
    void create_withBlankTitleAndMissingPeriodAndDate_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/bottles").with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": " ", "text": "Dear future us"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.writingPeriod").value("Please choose a writing period."))
                .andExpect(jsonPath("$.errors.opensAt").exists());

        assertThat(bottleRepository.count()).isZero();
    }

    @Test
    void create_withOpeningDateInThePast_returns400() throws Exception {
        mockMvc.perform(post("/api/bottles").with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Too late", "text": "Text", "writingPeriod": "ONE_DAY", "opensAt": "2020-01-01T00:00:00Z"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.opensAt").value("The opening date must be after the end of the writing period."));
    }

    @Test
    void create_withoutLogin_returns401() throws Exception {
        mockMvc.perform(post("/api/bottles").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Title", "text": "Text", "writingPeriod": "ONE_DAY", "opensAt": "2030-01-01T00:00:00Z"}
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
                .andExpect(jsonPath("$.createdByMe").value(true))
                .andExpect(jsonPath("$.text").doesNotExist());
    }

    @Test
    void listMine_includesBottlesIAmAMemberOf() throws Exception {
        AppUser lea = appUserRepository.save(new AppUser("2002", "Lea Example", Instant.parse("2026-12-01T10:00:00Z")));
        Bottle teamBottle = saveBottle(lea, "Team bottle", "2030-01-01T00:00:00Z", "2031-01-01T00:00:00Z");
        bottleMemberRepository.save(new BottleMember(teamBottle, mira, Instant.parse("2026-12-02T10:00:00Z")));

        mockMvc.perform(get("/api/bottles").with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Team bottle"));

        mockMvc.perform(get("/api/bottles/{id}", teamBottle.getId()).with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdByMe").value(false))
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

    @Test
    void get_duringTheWritingPeriod_showsTheOwnText() throws Exception {
        Bottle bottle = saveBottle(mira, "Still writing", "2030-01-01T00:00:00Z", "2031-01-01T00:00:00Z");

        mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("WRITING"))
                .andExpect(jsonPath("$.writingEndsAt").value("2030-01-01T00:00:00Z"))
                .andExpect(jsonPath("$.serverTime").exists())
                .andExpect(jsonPath("$.text").value("Secret text of Still writing"));
    }

    @Test
    void updateEntry_duringTheWritingPeriod_savesTheNewText() throws Exception {
        Bottle bottle = saveBottle(mira, "Still writing", "2030-01-01T00:00:00Z", "2031-01-01T00:00:00Z");

        mockMvc.perform(put("/api/bottles/{id}/entry", bottle.getId())
                        .with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "Changed my mind"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("WRITING"))
                .andExpect(jsonPath("$.text").value("Changed my mind"));

        assertThat(entryRepository.findAll()).extracting(Entry::getText).containsExactly("Changed my mind");
    }

    @Test
    void updateEntry_afterTheWritingPeriod_returns409() throws Exception {
        Bottle bottle = saveBottle(mira, "Sealed", "2031-01-01T00:00:00Z");

        mockMvc.perform(put("/api/bottles/{id}/entry", bottle.getId())
                        .with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "Too late"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("The writing period is over. The entry can no longer be changed."));

        assertThat(entryRepository.findAll()).extracting(Entry::getText).containsExactly("Secret text of Sealed");
    }

    @Test
    void updateEntry_withBlankText_returns400() throws Exception {
        Bottle bottle = saveBottle(mira, "Still writing", "2030-01-01T00:00:00Z", "2031-01-01T00:00:00Z");

        mockMvc.perform(put("/api/bottles/{id}/entry", bottle.getId())
                        .with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": " "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.text").value("Please write a message."));
    }

    @Test
    void updateEntry_onABottleOfAnotherUser_returns404() throws Exception {
        AppUser lea = appUserRepository.save(new AppUser("2002", "Lea Example", Instant.parse("2026-12-01T10:00:00Z")));
        Bottle bottle = saveBottle(lea, "Lea's bottle", "2030-01-01T00:00:00Z", "2031-01-01T00:00:00Z");

        mockMvc.perform(put("/api/bottles/{id}/entry", bottle.getId())
                        .with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "Not mine"}
                                """))
                .andExpect(status().isNotFound());

        assertThat(entryRepository.findAll()).extracting(Entry::getText).containsExactly("Secret text of Lea's bottle");
    }

    @Test
    void memberWritesOwnEntry_andNobodySeesTheOtherText() throws Exception {
        AppUser lea = appUserRepository.save(new AppUser("2002", "Lea Example", Instant.parse("2026-12-01T10:00:00Z")));
        Bottle bottle = saveBottle(mira, "Team bottle", "2030-01-01T00:00:00Z", "2031-01-01T00:00:00Z");
        bottleMemberRepository.save(new BottleMember(bottle, lea, Instant.parse("2026-12-02T10:00:00Z")));

        mockMvc.perform(put("/api/bottles/{id}/entry", bottle.getId())
                        .with(oauth2Login().oauth2User(user("2002"))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "Lea's secret"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Lea's secret"))
                .andExpect(jsonPath("$.members[1].displayName").value("Lea Example"))
                .andExpect(jsonPath("$.members[1].me").value(true))
                .andExpect(jsonPath("$.members[1].hasWritten").value(true));

        String miraView = mockMvc.perform(get("/api/bottles/{id}", bottle.getId())
                        .with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Secret text of Team bottle"))
                .andExpect(jsonPath("$.members.length()").value(2))
                .andExpect(jsonPath("$.members[0].displayName").value("Mira Example"))
                .andExpect(jsonPath("$.members[0].me").value(true))
                .andExpect(jsonPath("$.members[0].hasWritten").value(true))
                .andExpect(jsonPath("$.members[1].hasWritten").value(true))
                .andReturn().getResponse().getContentAsString();
        assertThat(miraView).doesNotContain("Lea's secret");

        String leaView = mockMvc.perform(get("/api/bottles/{id}", bottle.getId())
                        .with(oauth2Login().oauth2User(user("2002"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(leaView).doesNotContain("Secret text of Team bottle");
    }

    @Test
    void sealedBottle_showsWhoHasWritten_butNoText() throws Exception {
        AppUser lea = appUserRepository.save(new AppUser("2002", "Lea Example", Instant.parse("2026-12-01T10:00:00Z")));
        Bottle bottle = saveBottle(mira, "Sealed team bottle", "2031-01-01T00:00:00Z");
        bottleMemberRepository.save(new BottleMember(bottle, lea, Instant.parse("2023-12-02T10:00:00Z")));

        String leaView = mockMvc.perform(get("/api/bottles/{id}", bottle.getId())
                        .with(oauth2Login().oauth2User(user("2002"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("SEALED"))
                .andExpect(jsonPath("$.members[0].hasWritten").value(false))
                .andExpect(jsonPath("$.members[1].hasWritten").value(true))
                .andExpect(jsonPath("$.text").doesNotExist())
                .andExpect(jsonPath("$.entries").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        assertThat(leaView).doesNotContain("Secret text");
    }

    @Test
    void openedBottle_showsEveryMemberAllEntriesWithAuthors() throws Exception {
        AppUser lea = appUserRepository.save(new AppUser("2002", "Lea Example", Instant.parse("2026-12-01T10:00:00Z")));
        Bottle bottle = saveBottle(mira, "Opened team bottle", "2025-06-01T00:00:00Z");
        bottleMemberRepository.save(new BottleMember(bottle, lea, Instant.parse("2023-12-02T10:00:00Z")));
        Round round = roundRepository.findAll().getFirst();
        entryRepository.save(new Entry(round, lea, "Lea's words", Instant.parse("2024-02-01T00:00:00Z")));

        mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(user("2002"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("OPENED"))
                .andExpect(jsonPath("$.entries.length()").value(2))
                .andExpect(jsonPath("$.entries[0].authorName").value("Mira Example"))
                .andExpect(jsonPath("$.entries[0].mine").value(false))
                .andExpect(jsonPath("$.entries[0].text").value("Secret text of Opened team bottle"))
                .andExpect(jsonPath("$.entries[1].authorName").value("Lea Example"))
                .andExpect(jsonPath("$.entries[1].mine").value(true))
                .andExpect(jsonPath("$.entries[1].text").value("Lea's words"));

        mockMvc.perform(put("/api/bottles/{id}/entry", bottle.getId())
                        .with(oauth2Login().oauth2User(user("2002"))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "Changing history"}
                                """))
                .andExpect(status().isConflict());
    }

    private Bottle saveBottle(AppUser creator, String title, String opensAt) {
        return saveBottle(creator, title, "2024-01-01T00:00:00Z", opensAt);
    }

    private Bottle saveBottle(AppUser creator, String title, String writingEndsAt, String opensAt) {
        Instant createdAt = Instant.parse("2024-01-01T00:00:00Z");
        Bottle bottle = bottleRepository.save(new Bottle(title, creator, createdAt));
        Round round = roundRepository.save(new Round(bottle, 1, Instant.parse(writingEndsAt), Instant.parse(opensAt)));
        entryRepository.save(new Entry(round, creator, "Secret text of " + title, createdAt));
        bottleMemberRepository.save(new BottleMember(bottle, creator, createdAt));
        invitationRepository.save(new Invitation(bottle, createdAt));
        return bottle;
    }

    private static OAuth2User gitHubUser() {
        return user(GITHUB_ID);
    }

    private static OAuth2User user(String githubId) {
        return new DefaultOAuth2User(
                AuthorityUtils.createAuthorityList("OAUTH2_USER"),
                Map.of("id", githubId, "login", "user-" + githubId),
                "id");
    }
}
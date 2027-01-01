package com.codebyfrank.bottlepost.controller;

import com.codebyfrank.bottlepost.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import com.codebyfrank.bottlepost.model.Bottle;
import com.codebyfrank.bottlepost.model.BottleMember;
import com.codebyfrank.bottlepost.model.Invitation;
import com.codebyfrank.bottlepost.model.MemoryLink;
import com.codebyfrank.bottlepost.model.Entry;
import com.codebyfrank.bottlepost.model.Round;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.time.Instant;
import java.util.List;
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

    @Autowired
    private PlatformTransactionManager transactionManager;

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

    @Test
    void create_withGoals_showsThemToTheAuthorWhileWriting() throws Exception {
        String body = mockMvc.perform(post("/api/bottles").with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Goals", "text": "Text", "writingPeriod": "ONE_WEEK", "opensAt": "2030-01-01T00:00:00Z",
                                 "goals": ["Run a marathon", "Learn Spanish"]}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.id");

        mockMvc.perform(get("/api/bottles/{id}", id).with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goals.length()").value(2))
                .andExpect(jsonPath("$.goals[0].position").value(1))
                .andExpect(jsonPath("$.goals[0].text").value("Run a marathon"))
                .andExpect(jsonPath("$.goals[0].reached").doesNotExist())
                .andExpect(jsonPath("$.goals[1].text").value("Learn Spanish"));
    }

    @Test
    void updateEntry_withGoals_replacesThem_andOtherMembersDoNotSeeThem() throws Exception {
        AppUser lea = appUserRepository.save(new AppUser("2002", "Lea Example", Instant.parse("2026-12-01T10:00:00Z")));
        Bottle bottle = saveBottle(mira, "Still writing", "2030-01-01T00:00:00Z", "2031-01-01T00:00:00Z");
        bottleMemberRepository.save(new BottleMember(bottle, lea, Instant.parse("2026-12-02T10:00:00Z")));

        for (String goals : List.of("[\"One\", \"Two\", \"Three\"]", "[\"Mira's secret goal\"]")) {
            mockMvc.perform(put("/api/bottles/{id}/entry", bottle.getId())
                            .with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"text\": \"Words\", \"goals\": " + goals + "}"))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(jsonPath("$.goals.length()").value(1))
                .andExpect(jsonPath("$.goals[0].text").value("Mira's secret goal"));
        String leaView = mockMvc.perform(get("/api/bottles/{id}", bottle.getId())
                        .with(oauth2Login().oauth2User(user("2002"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goals").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        assertThat(leaView).doesNotContain("Mira's secret goal");
    }

    @Test
    void updateEntry_withSixGoals_returns400() throws Exception {
        Bottle bottle = saveBottle(mira, "Still writing", "2030-01-01T00:00:00Z", "2031-01-01T00:00:00Z");

        mockMvc.perform(put("/api/bottles/{id}/entry", bottle.getId())
                        .with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "Words", "goals": ["1", "2", "3", "4", "5", "6"]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.goals").value("An entry can have at most 5 goals."));
    }

    @Test
    void updateEntry_withABlankGoal_returns400() throws Exception {
        Bottle bottle = saveBottle(mira, "Still writing", "2030-01-01T00:00:00Z", "2031-01-01T00:00:00Z");

        mockMvc.perform(put("/api/bottles/{id}/entry", bottle.getId())
                        .with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "Words", "goals": ["Fine", " "]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['goals[1]']").value("A goal cannot be empty."));
    }

    @Test
    void sealedBottle_hidesTheOwnGoals() throws Exception {
        Bottle bottle = saveBottle(mira, "Sealed", "2031-01-01T00:00:00Z");
        addGoals("Secret goal");

        String view = mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goals").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        assertThat(view).doesNotContain("Secret goal");
    }

    @Test
    void openedBottle_showsTheGoals_andTheAuthorMarksOne() throws Exception {
        Bottle bottle = saveBottle(mira, "Opened", "2025-06-01T00:00:00Z");
        addGoals("Run a marathon", "Learn Spanish");

        mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[0].goals.length()").value(2))
                .andExpect(jsonPath("$.entries[0].goals[1].text").value("Learn Spanish"));

        mockMvc.perform(put("/api/bottles/{id}/entry/goals/{position}", bottle.getId(), 2)
                        .with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reached": true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("OPENED"))
                .andExpect(jsonPath("$.goals[1].reached").value(true))
                .andExpect(jsonPath("$.entries[0].goals[0].reached").doesNotExist())
                .andExpect(jsonPath("$.entries[0].goals[1].reached").value(true));
    }

    @Test
    void markGoal_beforeOpening_returns409() throws Exception {
        Bottle bottle = saveBottle(mira, "Sealed", "2031-01-01T00:00:00Z");
        addGoals("Run a marathon");

        mockMvc.perform(put("/api/bottles/{id}/entry/goals/{position}", bottle.getId(), 1)
                        .with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reached": true}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Goals can only be marked once the bottle is opened."));
    }

    @Test
    void markGoal_withAnUnknownPosition_returns404() throws Exception {
        Bottle bottle = saveBottle(mira, "Opened", "2025-06-01T00:00:00Z");
        addGoals("Run a marathon");

        mockMvc.perform(put("/api/bottles/{id}/entry/goals/{position}", bottle.getId(), 3)
                        .with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reached": true}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void markGoal_withoutAnAnswer_returns400() throws Exception {
        Bottle bottle = saveBottle(mira, "Opened", "2025-06-01T00:00:00Z");
        addGoals("Run a marathon");

        mockMvc.perform(put("/api/bottles/{id}/entry/goals/{position}", bottle.getId(), 1)
                        .with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.reached").value("Please say whether the goal was reached."));
    }

    @Test
    void markGoal_onABottleOfAnotherUser_returns404() throws Exception {
        AppUser lea = appUserRepository.save(new AppUser("2002", "Lea Example", Instant.parse("2026-12-01T10:00:00Z")));
        Bottle bottle = saveBottle(lea, "Lea's bottle", "2025-06-01T00:00:00Z");
        addGoals("Lea's goal");

        mockMvc.perform(put("/api/bottles/{id}/entry/goals/{position}", bottle.getId(), 1)
                        .with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reached": true}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void markGoal_withoutLogin_returns401() throws Exception {
        mockMvc.perform(put("/api/bottles/{id}/entry/goals/{position}", UUID.randomUUID(), 1).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reached": true}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void throwBack_startsANewRound_whereEveryMemberWritesAgain_andTheFirstRoundStaysReadable() throws Exception {
        AppUser lea = appUserRepository.save(new AppUser("2002", "Lea Example", Instant.parse("2026-12-01T10:00:00Z")));
        Bottle bottle = saveBottle(mira, "Every year", "2025-06-01T00:00:00Z");
        bottleMemberRepository.save(new BottleMember(bottle, lea, Instant.parse("2024-02-01T10:00:00Z")));

        mockMvc.perform(post("/api/bottles/{id}/rounds", bottle.getId())
                        .with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"writingPeriod": "ONE_WEEK", "opensAt": "2099-01-01T00:00:00Z"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.round").value(2))
                .andExpect(jsonPath("$.state").value("WRITING"))
                .andExpect(jsonPath("$.opensAt").value("2099-01-01T00:00:00Z"))
                .andExpect(jsonPath("$.text").doesNotExist())
                .andExpect(jsonPath("$.entries").doesNotExist())
                .andExpect(jsonPath("$.members[0].hasWritten").value(false))
                .andExpect(jsonPath("$.earlierRounds[0].number").value(1))
                .andExpect(jsonPath("$.earlierRounds[0].entries[0].text").value("Secret text of Every year"));

        mockMvc.perform(get("/api/bottles").with(oauth2Login().oauth2User(user("2002"))))
                .andExpect(jsonPath("$[0].round").value(2))
                .andExpect(jsonPath("$[0].state").value("WRITING"));

        mockMvc.perform(put("/api/bottles/{id}/entry", bottle.getId())
                        .with(oauth2Login().oauth2User(user("2002"))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "Lea in round two"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Lea in round two"))
                .andExpect(jsonPath("$.members[1].hasWritten").value(true));

        String miraView = mockMvc.perform(get("/api/bottles/{id}", bottle.getId())
                        .with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(jsonPath("$.round").value(2))
                .andExpect(jsonPath("$.text").doesNotExist())
                .andExpect(jsonPath("$.earlierRounds[0].entries[0].mine").value(true))
                .andReturn().getResponse().getContentAsString();
        assertThat(miraView).doesNotContain("Lea in round two");
        assertThat(entryRepository.count()).isEqualTo(2);
    }

    @Test
    void someoneWhoJoinsInTheSecondRound_doesNotReadTheFirst() throws Exception {
        appUserRepository.save(new AppUser("3003", "Tom Example", Instant.parse("2026-12-01T10:00:00Z")));
        Bottle bottle = saveBottle(mira, "Every year", "2025-06-01T00:00:00Z");
        throwBack(bottle);
        String code = invitationRepository.findAll().getFirst().getCode();

        mockMvc.perform(post("/api/invites").with(oauth2Login().oauth2User(user("3003"))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\": \"" + code + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.round").value(2))
                .andExpect(jsonPath("$.state").value("WRITING"));

        String tomView = mockMvc.perform(get("/api/bottles/{id}", bottle.getId())
                        .with(oauth2Login().oauth2User(user("3003"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.round").value(2))
                .andExpect(jsonPath("$.earlierRounds.length()").value(0))
                .andReturn().getResponse().getContentAsString();
        assertThat(tomView).doesNotContain("Secret text of Every year");
    }

    @Test
    void throwBack_beforeOpening_returns409() throws Exception {
        Bottle bottle = saveBottle(mira, "Sealed", "2031-01-01T00:00:00Z");

        mockMvc.perform(throwBackRequest(bottle, GITHUB_ID, """
                        {"writingPeriod": "ONE_WEEK", "opensAt": "2099-01-01T00:00:00Z"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("A bottle can only be thrown back once it is opened."));

        assertThat(roundRepository.count()).isEqualTo(1);
    }

    @Test
    void throwBack_twice_returns409TheSecondTime_becauseTheNewRoundIsNotOpened() throws Exception {
        Bottle bottle = saveBottle(mira, "Every year", "2025-06-01T00:00:00Z");
        throwBack(bottle);

        mockMvc.perform(throwBackRequest(bottle, GITHUB_ID, """
                        {"writingPeriod": "ONE_WEEK", "opensAt": "2099-01-01T00:00:00Z"}
                        """))
                .andExpect(status().isConflict());

        assertThat(roundRepository.count()).isEqualTo(2);
    }

    @Test
    void throwBack_byAMemberWhoIsNotTheCreator_returns404() throws Exception {
        AppUser lea = appUserRepository.save(new AppUser("2002", "Lea Example", Instant.parse("2026-12-01T10:00:00Z")));
        Bottle bottle = saveBottle(mira, "Every year", "2025-06-01T00:00:00Z");
        bottleMemberRepository.save(new BottleMember(bottle, lea, Instant.parse("2023-12-02T10:00:00Z")));

        mockMvc.perform(throwBackRequest(bottle, "2002", """
                        {"writingPeriod": "ONE_WEEK", "opensAt": "2099-01-01T00:00:00Z"}
                        """))
                .andExpect(status().isNotFound());

        assertThat(roundRepository.count()).isEqualTo(1);
    }

    @Test
    void throwBack_withAnOpeningDateInThePast_returns400() throws Exception {
        Bottle bottle = saveBottle(mira, "Every year", "2025-06-01T00:00:00Z");

        mockMvc.perform(throwBackRequest(bottle, GITHUB_ID, """
                        {"writingPeriod": "ONE_WEEK", "opensAt": "2020-01-01T00:00:00Z"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.opensAt").value("The opening date must be after the end of the writing period."));
    }

    @Test
    void throwBack_withoutPeriodAndDate_returns400WithFieldErrors() throws Exception {
        Bottle bottle = saveBottle(mira, "Every year", "2025-06-01T00:00:00Z");

        mockMvc.perform(throwBackRequest(bottle, GITHUB_ID, "{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.writingPeriod").value("Please choose a writing period."))
                .andExpect(jsonPath("$.errors.opensAt").value("Please choose an opening date."));
    }

    @Test
    void throwBack_withoutLogin_returns401() throws Exception {
        mockMvc.perform(post("/api/bottles/{id}/rounds", UUID.randomUUID()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"writingPeriod": "ONE_WEEK", "opensAt": "2099-01-01T00:00:00Z"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void create_withAMemoryLink_showsItToTheAuthorWhileWriting_butNotInTheList() throws Exception {
        String body = mockMvc.perform(post("/api/bottles").with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Demo", "text": "Text", "writingPeriod": "ONE_WEEK", "opensAt": "2030-01-01T00:00:00Z",
                                 "link": {"url": "https://youtu.be/abc123?t=42", "label": "Our first demo",
                                          "note": "At 0:42 the deploy works."}}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.id");
        assertThat(body).doesNotContain("youtu.be");

        mockMvc.perform(get("/api/bottles/{id}", id).with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.link.url").value("https://youtu.be/abc123?t=42"))
                .andExpect(jsonPath("$.link.label").value("Our first demo"))
                .andExpect(jsonPath("$.link.note").value("At 0:42 the deploy works."));

        String list = mockMvc.perform(get("/api/bottles").with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(list).doesNotContain("youtu.be").doesNotContain("Our first demo");
    }

    @Test
    void updateEntry_changesKeepsAndRemovesTheMemoryLink() throws Exception {
        Bottle bottle = saveBottle(mira, "Still writing", "2030-01-01T00:00:00Z", "2031-01-01T00:00:00Z");

        mockMvc.perform(updateEntryRequest(bottle, """
                        {"text": "Words", "link": {"url": "https://example.com/blog/first-post"}}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.link.url").value("https://example.com/blog/first-post"))
                .andExpect(jsonPath("$.link.label").doesNotExist())
                .andExpect(jsonPath("$.link.note").doesNotExist());

        // Without "link" the link stays as it is.
        mockMvc.perform(updateEntryRequest(bottle, """
                        {"text": "Other words"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Other words"))
                .andExpect(jsonPath("$.link.url").value("https://example.com/blog/first-post"));

        mockMvc.perform(updateEntryRequest(bottle, """
                        {"text": "Other words", "link": {"url": "https://example.com/other", "label": "Our blog"}}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.link.url").value("https://example.com/other"))
                .andExpect(jsonPath("$.link.label").value("Our blog"));

        // A link with an empty url removes it.
        mockMvc.perform(updateEntryRequest(bottle, """
                        {"text": "Other words", "link": {"url": ""}}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.link").doesNotExist());
        mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(jsonPath("$.text").value("Other words"))
                .andExpect(jsonPath("$.link").doesNotExist());
    }

    @Test
    void updateEntry_withALinkThatIsNotAllowed_returns400AndChangesNothing() throws Exception {
        Bottle bottle = saveBottle(mira, "Still writing", "2030-01-01T00:00:00Z", "2031-01-01T00:00:00Z");
        Map<String, String> messageByLink = Map.of(
                "{\"url\": \"http://example.com/video\"}", "The link must start with https://.",
                "{\"url\": \"https://user:secret@example.com/video\"}",
                "The link must not contain a user name or a password.",
                "{\"url\": \"https://\"}", "This is not a valid link.",
                "{\"url\": \"\", \"note\": \"A note without a link\"}",
                "Please add a link, or remove the label and the note.",
                "{\"url\": \"https://example.com/" + "a".repeat(2048) + "\"}",
                "The link can have at most 2,048 characters.");

        for (Map.Entry<String, String> linkAndMessage : messageByLink.entrySet()) {
            mockMvc.perform(updateEntryRequest(bottle,
                            "{\"text\": \"New words\", \"link\": " + linkAndMessage.getKey() + "}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors['link.url']").value(linkAndMessage.getValue()));
        }
        mockMvc.perform(updateEntryRequest(bottle, "{\"text\": \"New words\", \"link\": {\"url\": "
                        + "\"https://example.com\", \"label\": \"" + "a".repeat(81) + "\", \"note\": \""
                        + "a".repeat(241) + "\"}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['link.label']").value("The label can have at most 80 characters."))
                .andExpect(jsonPath("$.errors['link.note']").value("The note can have at most 240 characters."));

        mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(jsonPath("$.text").value("Secret text of Still writing"))
                .andExpect(jsonPath("$.link").doesNotExist());
    }

    @Test
    void memoryLink_whileWriting_isOnlyShownToItsAuthor() throws Exception {
        AppUser lea = appUserRepository.save(new AppUser("2002", "Lea Example", Instant.parse("2026-12-01T10:00:00Z")));
        Bottle bottle = saveBottle(mira, "Still writing", "2030-01-01T00:00:00Z", "2031-01-01T00:00:00Z");
        bottleMemberRepository.save(new BottleMember(bottle, lea, Instant.parse("2026-12-02T10:00:00Z")));
        addLink();

        mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(jsonPath("$.link.url").value("https://example.com/secret-video"));
        String leaView = mockMvc.perform(get("/api/bottles/{id}", bottle.getId())
                        .with(oauth2Login().oauth2User(user("2002"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.link").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        assertThat(leaView).doesNotContain("secret-video").doesNotContain("Secret label").doesNotContain("Secret note");
    }

    @Test
    void memoryLink_whileSealed_isShownToNobody_notEvenItsAuthor() throws Exception {
        Bottle bottle = saveBottle(mira, "Sealed", "2031-01-01T00:00:00Z");
        addLink();

        String view = mockMvc.perform(get("/api/bottles/{id}", bottle.getId())
                        .with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("SEALED"))
                .andExpect(jsonPath("$.link").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        assertThat(view).doesNotContain("secret-video").doesNotContain("Secret label").doesNotContain("Secret note");

        mockMvc.perform(updateEntryRequest(bottle, """
                        {"text": "Too late", "link": {"url": "https://example.com/too-late"}}
                        """))
                .andExpect(status().isConflict());
    }

    @Test
    void memoryLink_afterTheOpening_isShownToEveryMember_alsoInAnEarlierRound() throws Exception {
        AppUser lea = appUserRepository.save(new AppUser("2002", "Lea Example", Instant.parse("2026-12-01T10:00:00Z")));
        appUserRepository.save(new AppUser("3003", "Tom Example", Instant.parse("2026-12-01T10:00:00Z")));
        Bottle bottle = saveBottle(mira, "Opened", "2025-06-01T00:00:00Z");
        bottleMemberRepository.save(new BottleMember(bottle, lea, Instant.parse("2024-02-01T10:00:00Z")));
        addLink();

        mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(user("2002"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[0].link.url").value("https://example.com/secret-video"))
                .andExpect(jsonPath("$.entries[0].link.label").value("Secret label"))
                .andExpect(jsonPath("$.entries[0].link.note").value("Secret note"));
        mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(user("3003"))))
                .andExpect(status().isNotFound());

        throwBack(bottle);

        mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(user("2002"))))
                .andExpect(jsonPath("$.round").value(2))
                .andExpect(jsonPath("$.link").doesNotExist())
                .andExpect(jsonPath("$.earlierRounds[0].entries[0].link.url")
                        .value("https://example.com/secret-video"));
    }

    @Test
    void entryWithoutAMemoryLink_hasNoLinkFieldAfterTheOpening() throws Exception {
        Bottle bottle = saveBottle(mira, "Opened", "2025-06-01T00:00:00Z");

        mockMvc.perform(get("/api/bottles/{id}", bottle.getId()).with(oauth2Login().oauth2User(gitHubUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[0].text").value("Secret text of Opened"))
                .andExpect(jsonPath("$.entries[0].link").doesNotExist());
    }

    private static org.springframework.test.web.servlet.RequestBuilder updateEntryRequest(Bottle bottle, String body) {
        return put("/api/bottles/{id}/entry", bottle.getId())
                .with(oauth2Login().oauth2User(gitHubUser())).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    /** Adds a memory link to the only entry in the database. */
    private void addLink() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            Entry entry = entryRepository.findAll().getFirst();
            entry.changeMemoryLink(
                    new MemoryLink("https://example.com/secret-video", "Secret label", "Secret note"));
        });
    }

    private void throwBack(Bottle bottle) throws Exception {
        mockMvc.perform(throwBackRequest(bottle, GITHUB_ID, """
                        {"writingPeriod": "ONE_WEEK", "opensAt": "2099-01-01T00:00:00Z"}
                        """))
                .andExpect(status().isCreated());
    }

    private static org.springframework.test.web.servlet.RequestBuilder throwBackRequest(Bottle bottle, String githubId,
                                                                                         String body) {
        return post("/api/bottles/{id}/rounds", bottle.getId())
                .with(oauth2Login().oauth2User(user(githubId))).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    /** Adds goals to the only entry in the database. */
    private void addGoals(String... texts) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            Entry entry = entryRepository.findAll().getFirst();
            entry.replaceGoals(List.of(texts));
        });
    }

    private Bottle saveBottle(AppUser creator, String title, String opensAt) {
        return saveBottle(creator, title, "2024-06-01T00:00:00Z", opensAt);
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
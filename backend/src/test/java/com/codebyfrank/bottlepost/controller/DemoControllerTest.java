package com.codebyfrank.bottlepost.controller;

import com.codebyfrank.bottlepost.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Demo mode is off by default: the demo endpoints behave as if they did not exist. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureMockMvc
class DemoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void status_withoutDemoMode_returns404() throws Exception {
        mockMvc.perform(get("/api/demo").with(oauth2Login()))
                .andExpect(status().isNotFound());
    }

    @Test
    void moveForward_withoutDemoMode_returns404() throws Exception {
        mockMvc.perform(post("/api/demo/forward").with(oauth2Login()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"step": "ONE_WEEK"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void reset_withoutDemoMode_returns404() throws Exception {
        mockMvc.perform(post("/api/demo/reset").with(oauth2Login()).with(csrf()))
                .andExpect(status().isNotFound());
    }
}

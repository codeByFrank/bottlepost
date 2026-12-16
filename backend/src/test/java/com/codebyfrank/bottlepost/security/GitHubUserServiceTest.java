package com.codebyfrank.bottlepost.security;

import com.codebyfrank.bottlepost.service.AppUserService;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GitHubUserServiceTest {

    private final AppUserService appUserService = mock(AppUserService.class);

    @SuppressWarnings("unchecked")
    private final OAuth2UserService<OAuth2UserRequest, OAuth2User> gitHub = mock(OAuth2UserService.class);

    private final GitHubUserService service = new GitHubUserService(appUserService, gitHub);

    @Test
    void loadUser_withName_registersTheName() {
        OAuth2User gitHubUser = gitHubUser(Map.of("id", "1001", "login", "mira-example", "name", "Mira Example"));
        when(gitHub.loadUser(any())).thenReturn(gitHubUser);

        OAuth2User result = service.loadUser(null);

        verify(appUserService).registerOrUpdate("1001", "Mira Example");
        assertThat(result).isSameAs(gitHubUser);
    }

    @Test
    void loadUser_withoutName_registersTheLogin() {
        when(gitHub.loadUser(any())).thenReturn(gitHubUser(Map.of("id", "1001", "login", "mira-example")));

        service.loadUser(null);

        verify(appUserService).registerOrUpdate("1001", "mira-example");
    }

    private static OAuth2User gitHubUser(Map<String, Object> attributes) {
        return new DefaultOAuth2User(AuthorityUtils.createAuthorityList("OAUTH2_USER"), attributes, "id");
    }
}
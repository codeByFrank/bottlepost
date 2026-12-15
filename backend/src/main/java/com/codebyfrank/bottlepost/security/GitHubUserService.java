package com.codebyfrank.bottlepost.security;

import com.codebyfrank.bottlepost.service.AppUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GitHubUserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private final AppUserService appUserService;
    private final DefaultOAuth2UserService delegate = new DefaultOAuth2UserService();

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) {
        OAuth2User gitHubUser = delegate.loadUser(userRequest);

        String githubId = gitHubUser.getName();
        String name = gitHubUser.getAttribute("name");
        String login = gitHubUser.getAttribute("login");
        String displayName = (name != null && !name.isBlank()) ? name : login;

        appUserService.registerOrUpdate(githubId, displayName);
        return gitHubUser;
    }
}
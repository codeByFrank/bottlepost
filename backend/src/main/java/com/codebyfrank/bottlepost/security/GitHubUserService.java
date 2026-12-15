package com.codebyfrank.bottlepost.security;

import com.codebyfrank.bottlepost.service.AppUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

@Service
public class GitHubUserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private final AppUserService appUserService;
    private final OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate;

    @Autowired
    public GitHubUserService(AppUserService appUserService) {
        this(appUserService, new DefaultOAuth2UserService());
    }

    GitHubUserService(AppUserService appUserService,
                      OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate) {
        this.appUserService = appUserService;
        this.delegate = delegate;
    }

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
package com.codebyfrank.bottlepost.controller;

import com.codebyfrank.bottlepost.dto.MeResponse;
import com.codebyfrank.bottlepost.service.AppUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {

    private final AppUserService appUserService;

    @GetMapping
    public MeResponse me(@AuthenticationPrincipal OAuth2User user) {
        return appUserService.getMe(user.getName());
    }
}
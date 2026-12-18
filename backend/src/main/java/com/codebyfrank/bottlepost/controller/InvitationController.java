package com.codebyfrank.bottlepost.controller;

import com.codebyfrank.bottlepost.dto.BottleResponse;
import com.codebyfrank.bottlepost.dto.InviteResponse;
import com.codebyfrank.bottlepost.service.InvitationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class InvitationController {

    private final InvitationService invitationService;

    @GetMapping("/api/bottles/{id}/invite")
    public InviteResponse getInvite(@AuthenticationPrincipal OAuth2User user, @PathVariable UUID id) {
        return invitationService.getInvite(user.getName(), id);
    }

    @PostMapping("/api/invites/{code}")
    public BottleResponse join(@AuthenticationPrincipal OAuth2User user, @PathVariable String code) {
        return invitationService.join(user.getName(), code);
    }
}

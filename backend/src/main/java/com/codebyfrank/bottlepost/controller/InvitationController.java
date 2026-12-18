package com.codebyfrank.bottlepost.controller;

import com.codebyfrank.bottlepost.dto.BottleResponse;
import com.codebyfrank.bottlepost.dto.InviteResponse;
import com.codebyfrank.bottlepost.dto.JoinRequest;
import com.codebyfrank.bottlepost.service.InvitationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    /** The code travels in the body, not in the path, so that a crafted code cannot change the target URL. */
    @PostMapping("/api/invites")
    public BottleResponse join(@AuthenticationPrincipal OAuth2User user, @Valid @RequestBody JoinRequest request) {
        return invitationService.join(user.getName(), request.code());
    }
}

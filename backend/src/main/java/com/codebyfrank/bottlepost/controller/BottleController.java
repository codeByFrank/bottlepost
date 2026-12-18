package com.codebyfrank.bottlepost.controller;

import com.codebyfrank.bottlepost.dto.BottleResponse;
import com.codebyfrank.bottlepost.dto.CreateBottleRequest;
import com.codebyfrank.bottlepost.service.BottleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bottles")
@RequiredArgsConstructor
public class BottleController {

    private final BottleService bottleService;

    @GetMapping
    public List<BottleResponse> listMine(@AuthenticationPrincipal OAuth2User user) {
        return bottleService.listMine(user.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BottleResponse create(@AuthenticationPrincipal OAuth2User user,
                                 @Valid @RequestBody CreateBottleRequest request) {
        return bottleService.create(user.getName(), request);
    }
}
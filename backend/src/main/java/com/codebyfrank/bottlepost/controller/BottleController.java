package com.codebyfrank.bottlepost.controller;

import com.codebyfrank.bottlepost.dto.BottleDetailResponse;
import com.codebyfrank.bottlepost.dto.BottleResponse;
import com.codebyfrank.bottlepost.dto.CreateBottleRequest;
import com.codebyfrank.bottlepost.dto.MarkGoalRequest;
import com.codebyfrank.bottlepost.dto.ThrowBackRequest;
import com.codebyfrank.bottlepost.dto.UpdateEntryRequest;
import com.codebyfrank.bottlepost.service.BottleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/bottles")
@RequiredArgsConstructor
public class BottleController {

    private final BottleService bottleService;

    @GetMapping
    public List<BottleResponse> listMine(@AuthenticationPrincipal OAuth2User user) {
        return bottleService.listMine(user.getName());
    }

    @GetMapping("/{id}")
    public BottleDetailResponse get(@AuthenticationPrincipal OAuth2User user, @PathVariable UUID id) {
        return bottleService.get(user.getName(), id);
    }

    @PutMapping("/{id}/entry")
    public BottleDetailResponse updateEntry(@AuthenticationPrincipal OAuth2User user, @PathVariable UUID id,
                                            @Valid @RequestBody UpdateEntryRequest request) {
        return bottleService.updateEntry(user.getName(), id, request.text(), request.goals(), request.link());
    }

    @PutMapping("/{id}/entry/goals/{position}")
    public BottleDetailResponse markGoal(@AuthenticationPrincipal OAuth2User user, @PathVariable UUID id,
                                         @PathVariable int position,
                                         @Valid @RequestBody MarkGoalRequest request) {
        return bottleService.markGoal(user.getName(), id, position, request.reached());
    }

    @PostMapping("/{id}/rounds")
    @ResponseStatus(HttpStatus.CREATED)
    public BottleDetailResponse throwBack(@AuthenticationPrincipal OAuth2User user, @PathVariable UUID id,
                                          @Valid @RequestBody ThrowBackRequest request) {
        return bottleService.throwBack(user.getName(), id, request.writingPeriod(), request.opensAt());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BottleResponse create(@AuthenticationPrincipal OAuth2User user,
                                 @Valid @RequestBody CreateBottleRequest request) {
        return bottleService.create(user.getName(), request);
    }
}
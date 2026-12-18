package com.codebyfrank.bottlepost.controller;

import com.codebyfrank.bottlepost.dto.DemoResponse;
import com.codebyfrank.bottlepost.dto.MoveClockRequest;
import com.codebyfrank.bottlepost.service.DemoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/demo")
@RequiredArgsConstructor
public class DemoController {

    private final DemoService demoService;

    @GetMapping
    public DemoResponse status() {
        return demoService.status();
    }

    @PostMapping("/forward")
    public DemoResponse moveForward(@Valid @RequestBody MoveClockRequest request) {
        return demoService.moveForward(request.step());
    }

    @PostMapping("/reset")
    public DemoResponse reset() {
        return demoService.reset();
    }
}

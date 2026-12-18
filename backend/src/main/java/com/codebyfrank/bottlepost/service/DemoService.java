package com.codebyfrank.bottlepost.service;

import com.codebyfrank.bottlepost.config.AdjustableClock;
import com.codebyfrank.bottlepost.dto.DemoResponse;
import com.codebyfrank.bottlepost.model.DemoStep;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;

@Service
public class DemoService {

    private final Clock clock;

    public DemoService(Clock clock) {
        this.clock = clock;
    }

    public DemoResponse status() {
        return toResponse(demoClock());
    }

    public DemoResponse moveForward(DemoStep step) {
        AdjustableClock demoClock = demoClock();
        demoClock.moveForward(step.getDuration());
        return toResponse(demoClock);
    }

    public DemoResponse reset() {
        AdjustableClock demoClock = demoClock();
        demoClock.reset();
        return toResponse(demoClock);
    }

    /** Without demo mode there is no demo: the endpoints answer 404, as if they did not exist. */
    private AdjustableClock demoClock() {
        if (clock instanceof AdjustableClock adjustableClock) {
            return adjustableClock;
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    private static DemoResponse toResponse(AdjustableClock demoClock) {
        return new DemoResponse(demoClock.getOffset().toSeconds());
    }
}

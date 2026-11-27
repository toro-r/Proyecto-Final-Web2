package com.finanz.controller;

import com.finanz.dto.ChallengeDtos.ChallengeResponse;
import com.finanz.dto.ChallengeDtos.ParticipationResponse;
import com.finanz.security.SecurityUtils;
import com.finanz.service.ChallengeService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/challenges")
public class ChallengeController {

    private final ChallengeService challengeService;

    public ChallengeController(ChallengeService challengeService) {
        this.challengeService = challengeService;
    }

    @GetMapping
    public List<ChallengeResponse> available() {
        return challengeService.available(SecurityUtils.currentUserId());
    }

    @GetMapping("/mine")
    public List<ParticipationResponse> mine() {
        return challengeService.mine(SecurityUtils.currentUserId());
    }

    @PostMapping("/{id}/join")
    @ResponseStatus(HttpStatus.CREATED)
    public ParticipationResponse join(@PathVariable Long id) {
        return challengeService.join(SecurityUtils.currentUserId(), id);
    }

    @DeleteMapping("/participations/{participationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(@PathVariable Long participationId) {
        challengeService.leave(SecurityUtils.currentUserId(), participationId);
    }
}

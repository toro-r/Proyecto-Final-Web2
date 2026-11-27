package com.finanz.controller;

import com.finanz.dto.GoalDtos.*;
import com.finanz.security.SecurityUtils;
import com.finanz.service.GoalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/goals")
public class GoalController {

    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping
    public List<GoalResponse> list() {
        return goalService.list(SecurityUtils.currentUserId());
    }

    @GetMapping("/{id}")
    public GoalResponse get(@PathVariable Long id) {
        return goalService.get(SecurityUtils.currentUserId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GoalResponse create(@Valid @RequestBody GoalRequest req) {
        return goalService.create(SecurityUtils.currentUserId(), req);
    }

    @PutMapping("/{id}")
    public GoalResponse update(@PathVariable Long id, @Valid @RequestBody GoalRequest req) {
        return goalService.update(SecurityUtils.currentUserId(), id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        goalService.delete(SecurityUtils.currentUserId(), id);
    }

    @GetMapping("/{id}/contributions")
    public List<ContributionResponse> contributions(@PathVariable Long id) {
        return goalService.listContributions(SecurityUtils.currentUserId(), id);
    }

    @PostMapping("/{id}/contributions")
    @ResponseStatus(HttpStatus.CREATED)
    public GoalResponse addContribution(@PathVariable Long id, @Valid @RequestBody ContributionRequest req) {
        return goalService.addContribution(SecurityUtils.currentUserId(), id, req);
    }

    @DeleteMapping("/{id}/contributions/{contributionId}")
    public GoalResponse deleteContribution(@PathVariable Long id, @PathVariable Long contributionId) {
        return goalService.deleteContribution(SecurityUtils.currentUserId(), id, contributionId);
    }
}

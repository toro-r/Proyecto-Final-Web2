package com.finanz.controller;

import com.finanz.dto.AdminDtos.MetricsResponse;
import com.finanz.dto.CategoryDtos.CategoryRequest;
import com.finanz.dto.CategoryDtos.CategoryResponse;
import com.finanz.dto.ChallengeDtos.ChallengeRequest;
import com.finanz.dto.ChallengeDtos.ChallengeResponse;
import com.finanz.service.AdminService;
import com.finanz.service.CategoryService;
import com.finanz.service.ChallengeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Solo ADMIN: categorías base, retos y métricas agregadas (sin datos financieros privados). */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final CategoryService categoryService;
    private final AdminService adminService;
    private final ChallengeService challengeService;

    public AdminController(CategoryService categoryService, AdminService adminService,
                           ChallengeService challengeService) {
        this.categoryService = categoryService;
        this.adminService = adminService;
        this.challengeService = challengeService;
    }

    @GetMapping("/metrics")
    public MetricsResponse metrics() {
        return adminService.metrics();
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return categoryService.listDefaults();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CategoryRequest req) {
        return categoryService.createDefault(req);
    }

    @PutMapping("/categories/{id}")
    public CategoryResponse updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest req) {
        return categoryService.updateDefault(id, req);
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Long id) {
        categoryService.deleteDefault(id);
    }

    @GetMapping("/challenges")
    public List<ChallengeResponse> challenges() {
        return challengeService.listAll();
    }

    @PostMapping("/challenges")
    @ResponseStatus(HttpStatus.CREATED)
    public ChallengeResponse createChallenge(@Valid @RequestBody ChallengeRequest req) {
        return challengeService.create(req);
    }

    @DeleteMapping("/challenges/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateChallenge(@PathVariable Long id) {
        challengeService.deactivate(id);
    }
}

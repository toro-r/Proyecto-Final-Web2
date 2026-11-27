package com.finanz.controller;

import com.finanz.dto.CategoryDtos.CategoryRequest;
import com.finanz.dto.CategoryDtos.CategoryResponse;
import com.finanz.entity.enums.TransactionType;
import com.finanz.security.SecurityUtils;
import com.finanz.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Categorías del usuario: ve las base y gestiona solo las personales. */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<CategoryResponse> list(@RequestParam(required = false) TransactionType tipo) {
        return categoryService.listForUser(SecurityUtils.currentUserId(), tipo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@Valid @RequestBody CategoryRequest req) {
        return categoryService.createPersonal(SecurityUtils.currentUserId(), req);
    }

    @PutMapping("/{id}")
    public CategoryResponse update(@PathVariable Long id, @Valid @RequestBody CategoryRequest req) {
        return categoryService.updatePersonal(SecurityUtils.currentUserId(), id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        categoryService.deletePersonal(SecurityUtils.currentUserId(), id);
    }
}

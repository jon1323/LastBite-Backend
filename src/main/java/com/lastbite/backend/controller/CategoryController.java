package com.lastbite.backend.controller;

import com.lastbite.backend.dto.category.CategoryResponse;
import com.lastbite.backend.service.CategoryService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    // 카테고리 목록 조회
    @GetMapping
    public ResponseEntity<List<CategoryResponse>>
    getCategories() {

        return ResponseEntity.ok(
                categoryService.getCategories()
        );
    }
}
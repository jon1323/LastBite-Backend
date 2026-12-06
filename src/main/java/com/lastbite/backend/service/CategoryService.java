package com.lastbite.backend.service;

import com.lastbite.backend.dto.category.CategoryResponse;
import com.lastbite.backend.repository.CategoryRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;

    // 활성 카테고리 목록 조회
    public List<CategoryResponse> getCategories() {

        return categoryRepository
                .findByActiveTrueOrderBySortOrderAsc()
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }
}
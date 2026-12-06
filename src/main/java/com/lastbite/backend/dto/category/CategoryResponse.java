package com.lastbite.backend.dto.category;

import com.lastbite.backend.entity.Category;

public record CategoryResponse(

        Long categoryId,

        String name,

        int sortOrder

) {

    public static CategoryResponse from(
            Category category
    ) {

        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getSortOrder()
        );
    }
}
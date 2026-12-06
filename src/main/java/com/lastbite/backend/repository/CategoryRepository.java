package com.lastbite.backend.repository;

import com.lastbite.backend.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository
        extends JpaRepository<Category, Long> {

    List<Category> findByActiveTrueOrderBySortOrderAsc();

    Optional<Category> findByName(String name);

    boolean existsByName(String name);
}
package com.coursework.stockkeeper.service;

import com.coursework.stockkeeper.dto.CategoryRequest;
import com.coursework.stockkeeper.entity.Category;

import java.util.List;

public interface CategoryService {

    Category createCategory(CategoryRequest request);

    Category updateCategory(Long categoryId, CategoryRequest request);

    void deleteCategory(Long categoryId);

    Category getCategoryById(Long categoryId);

    List<Category> getAllCategories();
}

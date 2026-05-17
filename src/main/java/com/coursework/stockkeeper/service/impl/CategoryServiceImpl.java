package com.coursework.stockkeeper.service.impl;

import com.coursework.stockkeeper.dto.CategoryRequest;
import com.coursework.stockkeeper.entity.Category;
import com.coursework.stockkeeper.exception.EntityNotFoundException;
import com.coursework.stockkeeper.exception.InvalidOperationException;
import com.coursework.stockkeeper.exception.ServiceValidationException;
import com.coursework.stockkeeper.repository.CategoryRepository;
import com.coursework.stockkeeper.repository.ProductRepository;
import com.coursework.stockkeeper.service.CategoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import org.springframework.data.domain.Sort;

@Service
@Transactional
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CategoryServiceImpl(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Override
    public Category createCategory(CategoryRequest request) {
        validateCategoryRequest(request);

        Category category = new Category();
        category.setName(request.name().trim());
        category.setDescription(normalizeText(request.description()));

        return categoryRepository.save(category);
    }

    @Override
    public Category updateCategory(Long categoryId, CategoryRequest request) {
        validateCategoryRequest(request);

        Category category = getCategoryById(categoryId);
        category.setName(request.name().trim());
        category.setDescription(normalizeText(request.description()));

        return categoryRepository.save(category);
    }

    @Override
    public void deleteCategory(Long categoryId) {
        Category category = getCategoryById(categoryId);
        long assignedProducts = productRepository.countByCategory_Id(categoryId);
        if (assignedProducts > 0) {
            throw new InvalidOperationException("Категорію не можна видалити, якщо до неї прив'язані товари.");
        }

        categoryRepository.delete(category);
    }

    @Override
    @Transactional(readOnly = true)
    public Category getCategoryById(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new EntityNotFoundException("Категорію не знайдено."));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Category> getAllCategories() {
        return categoryRepository.findAll(Sort.by(Sort.Direction.ASC, "name"));
    }

    private void validateCategoryRequest(CategoryRequest request) {
        if (request == null) {
            throw new ServiceValidationException("Дані категорії відсутні.");
        }

        if (isBlank(request.name())) {
            throw new ServiceValidationException("Назва категорії є обов'язковою.");
        }
    }

    private String normalizeText(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}

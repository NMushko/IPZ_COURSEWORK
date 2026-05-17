package com.coursework.stockkeeper.service.impl;

import com.coursework.stockkeeper.dto.CategoryRequest;
import com.coursework.stockkeeper.entity.Category;
import com.coursework.stockkeeper.exception.EntityNotFoundException;
import com.coursework.stockkeeper.exception.InvalidOperationException;
import com.coursework.stockkeeper.repository.CategoryRepository;
import com.coursework.stockkeeper.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Test
    void shouldPreventDeletingCategoryWhenProductsAssigned() {
        Category category = new Category();
        category.setName("Електроніка");
        setId(category, 1L);

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productRepository.countByCategory_Id(1L)).thenReturn(2L);

        assertThrows(InvalidOperationException.class, () -> categoryService.deleteCategory(1L));
    }

    @Test
    void shouldCreateCategory() {
        Category category = new Category();
        category.setName("Електроніка");
        when(categoryRepository.save(any(Category.class))).thenReturn(category);

        Category saved = categoryService.createCategory(new CategoryRequest("Електроніка", "Технічні товари"));

        assertEquals("Електроніка", saved.getName());
    }

    @Test
    void shouldUpdateCategory() {
        Category category = new Category();
        category.setName("Стара категорія");
        setId(category, 1L);

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Category updated = categoryService.updateCategory(1L, new CategoryRequest("Електроніка", "Опис"));

        assertEquals("Електроніка", updated.getName());
    }

    @Test
    void shouldDeleteEmptyCategory() {
        Category category = new Category();
        category.setName("Електроніка");
        setId(category, 1L);

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productRepository.countByCategory_Id(1L)).thenReturn(0L);
        doNothing().when(categoryRepository).delete(category);

        assertDoesNotThrow(() -> categoryService.deleteCategory(1L));
        verify(categoryRepository).delete(category);
    }

    @Test
    void shouldThrowWhenCategoryNotFound() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> categoryService.getCategoryById(99L));
    }

    private void setId(Object target, Long id) {
        try {
            var field = target.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(target, id);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}

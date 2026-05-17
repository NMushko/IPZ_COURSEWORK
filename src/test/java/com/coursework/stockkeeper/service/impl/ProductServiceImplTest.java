package com.coursework.stockkeeper.service.impl;

import com.coursework.stockkeeper.dto.ProductComponentRequest;
import com.coursework.stockkeeper.dto.ProductRequest;
import com.coursework.stockkeeper.entity.Category;
import com.coursework.stockkeeper.entity.Component;
import com.coursework.stockkeeper.entity.Product;
import com.coursework.stockkeeper.exception.DuplicateProductCodeException;
import com.coursework.stockkeeper.exception.EntityNotFoundException;
import com.coursework.stockkeeper.exception.ServiceValidationException;
import com.coursework.stockkeeper.repository.CategoryRepository;
import com.coursework.stockkeeper.repository.ComponentRepository;
import com.coursework.stockkeeper.repository.ProductImageRepository;
import com.coursework.stockkeeper.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ComponentRepository componentRepository;
    @Mock
    private ProductImageRepository productImageRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    private Category category;
    private Component component;

    @BeforeEach
    void setUp() {
        category = new Category();
        category.setName("Електроніка");
        setId(category, 1L);

        component = new Component();
        component.setName("Акумулятор");
        setId(component, 10L);
    }

    @Test
    void shouldCreateProduct() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(componentRepository.findById(10L)).thenReturn(Optional.of(component));
        when(productRepository.existsByCode("PRD-001")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Product product = productService.createProduct(validRequest());

        assertEquals("Портативна колонка", product.getName());
        assertEquals("PRD-001", product.getCode());
        assertEquals(category, product.getCategory());
        assertEquals(1, product.getProductComponents().size());
    }

    @Test
    void shouldUpdateProduct() {
        Product existing = new Product();
        existing.setName("Старий товар");
        existing.setCode("OLD-001");
        existing.setCategory(category);
        existing.setPrice(BigDecimal.TEN);
        setId(existing, 5L);

        when(productRepository.findDetailedById(5L)).thenReturn(Optional.of(existing));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(componentRepository.findById(10L)).thenReturn(Optional.of(component));
        when(productRepository.existsByCodeAndIdNot("PRD-001", 5L)).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Product updated = productService.updateProduct(5L, validRequest());

        assertEquals("Портативна колонка", updated.getName());
        assertEquals("PRD-001", updated.getCode());
    }

    @Test
    void shouldRejectDuplicateProductCode() {
        when(productRepository.existsByCode("PRD-001")).thenReturn(true);

        assertThrows(DuplicateProductCodeException.class, () -> productService.createProduct(validRequest()));
    }

    @Test
    void shouldRejectEmptyProductName() {
        ProductRequest request = new ProductRequest(
                "   ",
                "PRD-001",
                "Опис",
                new BigDecimal("1999.99"),
                1L,
                List.of(),
                List.of()
        );

        assertThrows(ServiceValidationException.class, () -> productService.createProduct(request));
    }

    @Test
    void shouldRejectEmptyProductCode() {
        ProductRequest request = new ProductRequest(
                "Портативна колонка",
                "   ",
                "Опис",
                new BigDecimal("1999.99"),
                1L,
                List.of(),
                List.of()
        );

        assertThrows(ServiceValidationException.class, () -> productService.createProduct(request));
    }

    @Test
    void shouldRejectNonPositivePrice() {
        ProductRequest request = new ProductRequest(
                "Портативна колонка",
                "PRD-001",
                "Опис",
                BigDecimal.ZERO,
                1L,
                List.of(),
                List.of()
        );

        assertThrows(ServiceValidationException.class, () -> productService.createProduct(request));
    }

    @Test
    void shouldDeleteProduct() {
        Product existing = new Product();
        existing.setName("Портативна колонка");
        setId(existing, 5L);

        when(productRepository.findDetailedById(5L)).thenReturn(Optional.of(existing));
        doNothing().when(productRepository).delete(existing);

        productService.deleteProduct(5L);

        verify(productRepository).delete(existing);
    }

    @Test
    void shouldReturnProductById() {
        Product existing = new Product();
        existing.setName("Портативна колонка");
        setId(existing, 5L);

        when(productRepository.findDetailedById(5L)).thenReturn(Optional.of(existing));

        Product found = productService.getProductById(5L);

        assertEquals("Портативна колонка", found.getName());
    }

    @Test
    void shouldThrowWhenProductNotFound() {
        when(productRepository.findDetailedById(99L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> productService.getProductById(99L));
    }

    @Test
    void shouldReuseComponentForDifferentProducts() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(componentRepository.findById(10L)).thenReturn(Optional.of(component));
        when(productRepository.existsByCode("PRD-001")).thenReturn(false);
        when(productRepository.existsByCode("PRD-002")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductRequest secondRequest = new ProductRequest(
                "Навушники",
                "PRD-002",
                "Опис",
                new BigDecimal("999.99"),
                1L,
                List.of(new ProductComponentRequest(10L, BigDecimal.ONE, null)),
                List.of()
        );

        assertDoesNotThrow(() -> productService.createProduct(validRequest()));
        assertDoesNotThrow(() -> productService.createProduct(secondRequest));
    }

    @Test
    void shouldFilterProductsByQueryCategoryAndComponent() {
        Product first = new Product();
        first.setName("Портативна колонка");
        first.setCode("PRD-001");
        first.setDescription("Аудіопристрій");
        first.setCategory(category);
        first.setPrice(new BigDecimal("1500"));

        Product second = new Product();
        second.setName("Ноутбук");
        second.setCode("PRD-002");
        second.setDescription("Робоча станція");
        second.setCategory(category);
        second.setPrice(new BigDecimal("30000"));

        when(productRepository.findAllByOrderByNameAsc()).thenReturn(List.of(first, second));

        List<Product> products = productService.searchProducts("ноут", 1L, null);

        assertEquals(1, products.size());
        assertEquals("Ноутбук", products.getFirst().getName());
    }

    @Test
    void shouldSearchProductByCode() {
        Product product = buildProduct("Портативна колонка", "PRD-001", "Аудіопристрій", category, null);
        when(productRepository.findAllByOrderByNameAsc()).thenReturn(List.of(product));

        List<Product> products = productService.searchProducts("PRD-001", null, null);

        assertEquals(1, products.size());
        assertEquals("PRD-001", products.getFirst().getCode());
    }

    @Test
    void shouldSearchProductByDescription() {
        Product product = buildProduct("Портативна колонка", "PRD-001", "Бездротовий аудіопристрій", category, null);
        when(productRepository.findAllByOrderByNameAsc()).thenReturn(List.of(product));

        List<Product> products = productService.searchProducts("аудіо", null, null);

        assertEquals(1, products.size());
    }

    @Test
    void shouldFilterProductsByCategory() {
        Category secondCategory = new Category();
        secondCategory.setName("Меблі");
        setId(secondCategory, 2L);

        Product first = buildProduct("Колонка", "PRD-001", "Опис", category, null);
        Product second = buildProduct("Стілець", "PRD-002", "Опис", secondCategory, null);
        when(productRepository.findAllByOrderByNameAsc()).thenReturn(List.of(first, second));

        List<Product> products = productService.searchProducts(null, 2L, null);

        assertEquals(1, products.size());
        assertEquals("Стілець", products.getFirst().getName());
    }

    @Test
    void shouldFilterProductsByComponent() {
        Component secondComponent = new Component();
        secondComponent.setName("Динамік");
        setId(secondComponent, 22L);

        Product first = buildProduct("Колонка", "PRD-001", "Опис", category, component);
        Product second = buildProduct("Планшет", "PRD-002", "Опис", category, secondComponent);
        when(productRepository.findAllByOrderByNameAsc()).thenReturn(List.of(first, second));

        List<Product> products = productService.searchProducts(null, null, 22L);

        assertEquals(1, products.size());
        assertEquals("Планшет", products.getFirst().getName());
    }

    private ProductRequest validRequest() {
        return new ProductRequest(
                "Портативна колонка",
                "PRD-001",
                "Опис",
                new BigDecimal("1999.99"),
                1L,
                List.of(new ProductComponentRequest(10L, BigDecimal.ONE, null)),
                List.of()
        );
    }

    private Product buildProduct(String name, String code, String description, Category productCategory, Component assignedComponent) {
        Product product = new Product();
        product.setName(name);
        product.setCode(code);
        product.setDescription(description);
        product.setCategory(productCategory);
        product.setPrice(BigDecimal.TEN);

        if (assignedComponent != null) {
            var productComponent = new com.coursework.stockkeeper.entity.ProductComponent();
            productComponent.setComponent(assignedComponent);
            productComponent.setQuantity(BigDecimal.ONE);
            product.addProductComponent(productComponent);
        }

        return product;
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

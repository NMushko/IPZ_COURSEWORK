package com.coursework.stockkeeper.service.impl;

import com.coursework.stockkeeper.dto.ExportFileData;
import com.coursework.stockkeeper.dto.ImportExportResult;
import com.coursework.stockkeeper.dto.ProductRequest;
import com.coursework.stockkeeper.entity.Category;
import com.coursework.stockkeeper.entity.Component;
import com.coursework.stockkeeper.entity.ImportExportOperationLog;
import com.coursework.stockkeeper.entity.Product;
import com.coursework.stockkeeper.entity.UserAccount;
import com.coursework.stockkeeper.exception.ServiceValidationException;
import com.coursework.stockkeeper.repository.CategoryRepository;
import com.coursework.stockkeeper.repository.ComponentRepository;
import com.coursework.stockkeeper.repository.ImportExportOperationLogRepository;
import com.coursework.stockkeeper.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImportExportServiceImplTest {

    @Mock
    private ProductServiceImpl productService;
    @Mock
    private CategoryServiceImpl categoryService;
    @Mock
    private ComponentServiceImpl componentService;
    @Mock
    private UserAccountServiceImpl userAccountService;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ComponentRepository componentRepository;
    @Mock
    private ImportExportOperationLogRepository logRepository;

    @InjectMocks
    private ImportExportServiceImpl importExportService;

    private UserAccount userAccount;

    private UserAccount createUserAccount() {
        userAccount = new UserAccount();
        userAccount.setUsername("admin");
        userAccount.setFullName("Адміністратор системи");
        return userAccount;
    }

    @Test
    void shouldImportProductsFromCsv() {
        when(userAccountService.getUserByUsername("admin")).thenReturn(createUserAccount());
        when(logRepository.save(any(ImportExportOperationLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Category category = new Category();
        category.setName("Електроніка");
        setId(category, 1L);
        Component component = new Component();
        component.setName("Акумулятор");
        setId(component, 2L);

        when(categoryRepository.findByName("Електроніка")).thenReturn(Optional.of(category));
        when(componentRepository.findByName("Акумулятор")).thenReturn(Optional.of(component));
        when(productRepository.existsByCode("PRD-001")).thenReturn(false);
        when(productService.createProduct(any(ProductRequest.class))).thenReturn(new Product());

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "products.csv",
                "text/csv",
                ("name,code,category,description,price,components,imagePath\n" +
                        "Колонка,PRD-001,Електроніка,Опис,1999.99,Акумулятор,/uploads/products/a.jpg\n")
                        .getBytes(StandardCharsets.UTF_8)
        );

        ImportExportResult result = importExportService.importProducts(file, "admin");

        assertTrue(result.success());
        assertEquals(1, result.processedCount());
        assertEquals(0, result.failedCount());
        verify(productService).createProduct(any(ProductRequest.class));
    }

    @Test
    void shouldRejectInvalidImportFile() {
        MockMultipartFile file = new MockMultipartFile("file", "products.txt", "text/plain", new byte[0]);

        assertThrows(ServiceValidationException.class, () -> importExportService.importProducts(file, "admin"));
    }

    @Test
    void shouldExportProductsToCsv() {
        when(userAccountService.getUserByUsername("admin")).thenReturn(createUserAccount());
        when(logRepository.save(any(ImportExportOperationLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Category category = new Category();
        category.setName("Електроніка");
        setId(category, 1L);

        Product product = new Product();
        product.setName("Колонка");
        product.setCode("PRD-001");
        product.setDescription("Опис");
        product.setPrice(new BigDecimal("1999.99"));
        product.setCategory(category);

        when(productService.getAllProducts()).thenReturn(List.of(product));

        ExportFileData exportFileData = importExportService.exportProducts("admin");

        String csv = new String(exportFileData.content(), StandardCharsets.UTF_8);
        assertTrue(exportFileData.fileName().endsWith(".csv"));
        assertTrue(csv.contains("PRD-001"));
        assertTrue(csv.contains("Колонка"));
    }

    @Test
    void shouldLogOperations() {
        when(logRepository.findTop10ByOrderByCreatedAtDesc()).thenReturn(List.of(new ImportExportOperationLog()));

        assertEquals(1, importExportService.getRecentOperations().size());
    }

    @Test
    void shouldLogFailedImportRows() {
        when(userAccountService.getUserByUsername("admin")).thenReturn(createUserAccount());
        when(logRepository.save(any(ImportExportOperationLog.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(productRepository.existsByCode("PRD-001")).thenReturn(true);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "products.csv",
                "text/csv",
                ("name,code,category,description,price,components,imagePath\n" +
                        "Колонка,PRD-001,Електроніка,Опис,1999.99,Акумулятор,\n" +
                        "Колонка 2,PRD-001,Електроніка,Опис,999.99,Акумулятор,\n")
                        .getBytes(StandardCharsets.UTF_8)
        );

        ImportExportResult result = importExportService.importProducts(file, "admin");

        assertFalse(result.success());
        assertEquals(0, result.processedCount());
        assertEquals(2, result.failedCount());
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

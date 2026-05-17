package com.coursework.stockkeeper.service.impl;

import com.coursework.stockkeeper.dto.CategoryRequest;
import com.coursework.stockkeeper.dto.ComponentRequest;
import com.coursework.stockkeeper.dto.ExportFileData;
import com.coursework.stockkeeper.dto.ImportExportResult;
import com.coursework.stockkeeper.dto.ProductComponentRequest;
import com.coursework.stockkeeper.dto.ProductImageRequest;
import com.coursework.stockkeeper.dto.ProductRequest;
import com.coursework.stockkeeper.entity.Category;
import com.coursework.stockkeeper.entity.Component;
import com.coursework.stockkeeper.entity.ImportExportOperationLog;
import com.coursework.stockkeeper.entity.ImportExportOperationType;
import com.coursework.stockkeeper.entity.ImportExportStatus;
import com.coursework.stockkeeper.entity.Product;
import com.coursework.stockkeeper.entity.UserAccount;
import com.coursework.stockkeeper.exception.ServiceValidationException;
import com.coursework.stockkeeper.repository.CategoryRepository;
import com.coursework.stockkeeper.repository.ComponentRepository;
import com.coursework.stockkeeper.repository.ImportExportOperationLogRepository;
import com.coursework.stockkeeper.repository.ProductRepository;
import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import com.opencsv.exceptions.CsvValidationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class ImportExportServiceImpl implements com.coursework.stockkeeper.service.ImportExportService {

    private static final String[] CSV_HEADER = {
            "name", "code", "category", "description", "price", "components", "imagePath"
    };

    private final ProductServiceImpl productService;
    private final CategoryServiceImpl categoryService;
    private final ComponentServiceImpl componentService;
    private final UserAccountServiceImpl userAccountService;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ComponentRepository componentRepository;
    private final ImportExportOperationLogRepository importExportOperationLogRepository;

    public ImportExportServiceImpl(
            ProductServiceImpl productService,
            CategoryServiceImpl categoryService,
            ComponentServiceImpl componentService,
            UserAccountServiceImpl userAccountService,
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            ComponentRepository componentRepository,
            ImportExportOperationLogRepository importExportOperationLogRepository
    ) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.componentService = componentService;
        this.userAccountService = userAccountService;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.componentRepository = componentRepository;
        this.importExportOperationLogRepository = importExportOperationLogRepository;
    }

    @Override
    public ImportExportResult importProducts(MultipartFile file, String username) {
        validateImportFile(file);

        UserAccount performedBy = userAccountService.getUserByUsername(username);
        int successCount = 0;
        List<String> errors = new ArrayList<>();
        Set<String> importedCodes = new LinkedHashSet<>();

        try (CSVReader csvReader = new CSVReader(new InputStreamReader(
                new ByteArrayInputStream(file.getBytes()), StandardCharsets.UTF_8
        ))) {
            String[] header = csvReader.readNext();
            validateHeader(header);

            String[] row;
            int rowIndex = 1;
            while ((row = csvReader.readNext()) != null) {
                rowIndex++;
                try {
                    ProductRequest request = mapRowToRequest(row, importedCodes);
                    productService.createProduct(request);
                    importedCodes.add(request.code().trim());
                    successCount++;
                } catch (RuntimeException exception) {
                    errors.add("Рядок " + rowIndex + ": " + exception.getMessage());
                }
            }
        } catch (IOException | CsvValidationException exception) {
            String message = "Не вдалося опрацювати файл імпорту.";
            saveLog(performedBy, ImportExportOperationType.IMPORT, file.getOriginalFilename(),
                    ImportExportStatus.FAILED, message);
            throw new ServiceValidationException(message);
        }

        ImportExportStatus status = errors.isEmpty() ? ImportExportStatus.SUCCESS : ImportExportStatus.FAILED;
        String details = errors.isEmpty()
                ? "Імпорт завершено без помилок."
                : String.join(" ", errors);
        saveLog(performedBy, ImportExportOperationType.IMPORT, file.getOriginalFilename(), status, details);

        String message = errors.isEmpty()
                ? "Імпорт завершено успішно."
                : "Імпорт завершено з помилками.";
        return new ImportExportResult(message.startsWith("Імпорт завершено успішно"), message, successCount, errors.size());
    }

    @Override
    @Transactional(readOnly = true)
    public ExportFileData exportProducts(String username) {
        UserAccount performedBy = userAccountService.getUserByUsername(username);
        List<Product> products = productService.getAllProducts();
        String fileName = "products-export-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".csv";

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             CSVWriter csvWriter = new CSVWriter(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8))) {
            csvWriter.writeNext(CSV_HEADER);
            for (Product product : products) {
                csvWriter.writeNext(new String[]{
                        safeValue(product.getName()),
                        safeValue(product.getCode()),
                        product.getCategory() == null ? "" : safeValue(product.getCategory().getName()),
                        safeValue(product.getDescription()),
                        product.getPrice() == null ? "" : product.getPrice().toPlainString(),
                        product.getProductComponents().stream()
                                .map(productComponent -> productComponent.getComponent().getName())
                                .distinct()
                                .reduce((left, right) -> left + "|" + right)
                                .orElse(""),
                        product.getPrimaryImage() == null ? "" : safeValue(product.getPrimaryImage().getStoragePath())
                });
            }
            csvWriter.flush();

            saveLog(performedBy, ImportExportOperationType.EXPORT, fileName,
                    ImportExportStatus.SUCCESS, "Експорт завершено успішно.");
            return new ExportFileData(fileName, outputStream.toByteArray());
        } catch (IOException exception) {
            saveLog(performedBy, ImportExportOperationType.EXPORT, fileName,
                    ImportExportStatus.FAILED, "Не вдалося сформувати файл експорту.");
            throw new ServiceValidationException("Не вдалося сформувати файл експорту.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ImportExportOperationLog> getRecentOperations() {
        return importExportOperationLogRepository.findTop10ByOrderByCreatedAtDesc();
    }

    private ProductRequest mapRowToRequest(String[] row, Set<String> importedCodes) {
        String name = valueAt(row, 0);
        String code = valueAt(row, 1);
        String categoryName = valueAt(row, 2);
        String description = valueAt(row, 3);
        String priceText = valueAt(row, 4);
        String componentNames = valueAt(row, 5);
        String imagePath = valueAt(row, 6);

        if (name.isBlank()) {
            throw new ServiceValidationException("Назва товару є обов'язковою.");
        }
        if (code.isBlank()) {
            throw new ServiceValidationException("Код товару є обов'язковим.");
        }
        if (categoryName.isBlank()) {
            throw new ServiceValidationException("Категорія товару є обов'язковою.");
        }
        if (importedCodes.contains(code.trim()) || productRepository.existsByCode(code.trim())) {
            throw new ServiceValidationException("Код товару повинен бути унікальним.");
        }

        BigDecimal price;
        try {
            price = new BigDecimal(priceText.trim());
        } catch (NumberFormatException exception) {
            throw new ServiceValidationException("Ціна товару має некоректний формат.");
        }
        if (price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceValidationException("Ціна товару повинна бути більшою за нуль.");
        }

        Category category = resolveCategory(categoryName);
        List<ProductComponentRequest> componentRequests = resolveComponents(componentNames);
        List<ProductImageRequest> imageRequests = imagePath.isBlank()
                ? List.of()
                : List.of(new ProductImageRequest(extractFileName(imagePath), extractFileName(imagePath), null, imagePath.trim(), true));

        return new ProductRequest(
                name.trim(),
                code.trim(),
                description.isBlank() ? null : description.trim(),
                price,
                category.getId(),
                componentRequests,
                imageRequests
        );
    }

    private Category resolveCategory(String categoryName) {
        return categoryRepository.findByName(categoryName.trim())
                .orElseGet(() -> categoryService.createCategory(new CategoryRequest(categoryName.trim(), null)));
    }

    private List<ProductComponentRequest> resolveComponents(String componentNames) {
        if (componentNames == null || componentNames.trim().isEmpty()) {
            return List.of();
        }

        List<ProductComponentRequest> componentRequests = new ArrayList<>();
        Set<String> uniqueNames = new LinkedHashSet<>();
        for (String rawName : componentNames.split("\\|")) {
            String componentName = rawName.trim();
            if (componentName.isEmpty() || !uniqueNames.add(componentName.toLowerCase())) {
                continue;
            }

            Component component = componentRepository.findByName(componentName)
                    .orElseGet(() -> componentService.createComponent(new ComponentRequest(componentName, null)));
            componentRequests.add(new ProductComponentRequest(component.getId(), BigDecimal.ONE, null));
        }

        return componentRequests;
    }

    private void validateImportFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ServiceValidationException("Файл для імпорту не вибрано.");
        }

        String originalFileName = file.getOriginalFilename();
        if (originalFileName == null || !originalFileName.toLowerCase().endsWith(".csv")) {
            throw new ServiceValidationException("Підтримується лише формат CSV.");
        }
    }

    private void validateHeader(String[] header) {
        if (header == null || header.length < CSV_HEADER.length) {
            throw new ServiceValidationException("Файл імпорту має некоректний заголовок.");
        }

        for (int i = 0; i < CSV_HEADER.length; i++) {
            if (!CSV_HEADER[i].equalsIgnoreCase(valueAt(header, i))) {
                throw new ServiceValidationException("Файл імпорту має некоректний заголовок.");
            }
        }
    }

    private void saveLog(
            UserAccount performedBy,
            ImportExportOperationType operationType,
            String fileName,
            ImportExportStatus status,
            String details
    ) {
        ImportExportOperationLog log = new ImportExportOperationLog();
        log.setPerformedBy(performedBy);
        log.setOperationType(operationType);
        log.setStatus(status);
        log.setFileName(fileName == null || fileName.isBlank() ? "unknown.csv" : fileName);
        log.setDetails(details);
        importExportOperationLogRepository.save(log);
    }

    private String valueAt(String[] row, int index) {
        return index < row.length && row[index] != null ? row[index].trim() : "";
    }

    private String safeValue(String value) {
        return value == null ? "" : value;
    }

    private String extractFileName(String path) {
        int slashIndex = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return slashIndex >= 0 ? path.substring(slashIndex + 1) : path;
    }
}

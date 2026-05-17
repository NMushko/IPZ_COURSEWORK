package com.coursework.stockkeeper.service.impl;

import com.coursework.stockkeeper.dto.ProductComponentRequest;
import com.coursework.stockkeeper.dto.ProductImageRequest;
import com.coursework.stockkeeper.dto.ProductRequest;
import com.coursework.stockkeeper.entity.Category;
import com.coursework.stockkeeper.entity.Component;
import com.coursework.stockkeeper.entity.Product;
import com.coursework.stockkeeper.entity.ProductComponent;
import com.coursework.stockkeeper.entity.ProductImage;
import com.coursework.stockkeeper.exception.DuplicateProductCodeException;
import com.coursework.stockkeeper.exception.EntityNotFoundException;
import com.coursework.stockkeeper.exception.ServiceValidationException;
import com.coursework.stockkeeper.repository.CategoryRepository;
import com.coursework.stockkeeper.repository.ComponentRepository;
import com.coursework.stockkeeper.repository.ProductImageRepository;
import com.coursework.stockkeeper.repository.ProductRepository;
import com.coursework.stockkeeper.service.ProductService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ComponentRepository componentRepository;
    private final ProductImageRepository productImageRepository;

    public ProductServiceImpl(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            ComponentRepository componentRepository,
            ProductImageRepository productImageRepository
    ) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.componentRepository = componentRepository;
        this.productImageRepository = productImageRepository;
    }

    @Override
    public Product createProduct(ProductRequest request) {
        validateProductRequest(request, null);

        Product product = new Product();
        applyProductData(product, request);

        return productRepository.save(product);
    }

    @Override
    public Product updateProduct(Long productId, ProductRequest request) {
        validateProductRequest(request, productId);

        Product product = getProductById(productId);
        applyProductData(product, request);

        return productRepository.save(product);
    }

    @Override
    public void deleteProduct(Long productId) {
        Product product = getProductById(productId);
        productRepository.delete(product);
    }

    @Override
    @Transactional(readOnly = true)
    public Product getProductById(Long productId) {
        return productRepository.findDetailedById(productId)
                .orElseThrow(() -> new EntityNotFoundException("Товар не знайдено."));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Product> getAllProducts() {
        return productRepository.findAllByOrderByNameAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Product> searchProducts(String query, Long categoryId, Long componentId) {
        String normalizedQuery = query == null ? null : query.trim().toLowerCase();

        return getAllProducts().stream()
                .filter(product -> matchesQuery(product, normalizedQuery))
                .filter(product -> matchesCategory(product, categoryId))
                .filter(product -> matchesComponent(product, componentId))
                .toList();
    }

    @Override
    public Product assignCategory(Long productId, Long categoryId) {
        Product product = getProductById(productId);
        Category category = findCategory(categoryId);
        product.setCategory(category);

        return productRepository.save(product);
    }

    @Override
    public Product assignComponents(Long productId, List<ProductComponentRequest> componentRequests) {
        Product product = getProductById(productId);
        replaceComponents(product, componentRequests);

        return productRepository.save(product);
    }

    @Override
    public ProductImage saveProductImage(Long productId, ProductImageRequest imageRequest) {
        Product product = getProductById(productId);
        validateImageRequest(imageRequest);

        if (imageRequest.primaryImage()) {
            product.getImages().forEach(existingImage -> existingImage.setPrimaryImage(false));
        }

        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setFileName(imageRequest.fileName().trim());
        image.setOriginalFileName(normalizeText(imageRequest.originalFileName()));
        image.setContentType(normalizeText(imageRequest.contentType()));
        image.setStoragePath(imageRequest.storagePath().trim());
        image.setPrimaryImage(imageRequest.primaryImage());

        ProductImage savedImage = productImageRepository.save(image);
        product.addImage(savedImage);
        productRepository.save(product);

        return savedImage;
    }

    private void applyProductData(Product product, ProductRequest request) {
        product.setName(request.name().trim());
        product.setCode(request.code().trim());
        product.setDescription(normalizeText(request.description()));
        product.setPrice(request.price());
        product.setCategory(findCategory(request.categoryId()));

        replaceComponents(product, request.components());
        replaceImages(product, request.images());
    }

    private void replaceComponents(Product product, List<ProductComponentRequest> componentRequests) {
        product.clearProductComponents();

        for (ProductComponentRequest componentRequest : safeList(componentRequests)) {
            validateComponentAssignment(componentRequest);

            Component component = findComponent(componentRequest.componentId());
            ProductComponent productComponent = new ProductComponent();
            productComponent.setComponent(component);
            productComponent.setQuantity(componentRequest.quantity());
            productComponent.setNotes(normalizeText(componentRequest.notes()));

            product.addProductComponent(productComponent);
        }
    }

    private void replaceImages(Product product, List<ProductImageRequest> imageRequests) {
        product.clearImages();

        for (ProductImageRequest imageRequest : safeList(imageRequests)) {
            validateImageRequest(imageRequest);

            ProductImage image = new ProductImage();
            image.setFileName(imageRequest.fileName().trim());
            image.setOriginalFileName(normalizeText(imageRequest.originalFileName()));
            image.setContentType(normalizeText(imageRequest.contentType()));
            image.setStoragePath(imageRequest.storagePath().trim());
            image.setPrimaryImage(imageRequest.primaryImage());

            product.addImage(image);
        }
    }

    private void validateProductRequest(ProductRequest request, Long currentProductId) {
        if (request == null) {
            throw new ServiceValidationException("Дані товару відсутні.");
        }

        if (isBlank(request.name())) {
            throw new ServiceValidationException("Назва товару є обов'язковою.");
        }

        if (isBlank(request.code())) {
            throw new ServiceValidationException("Код товару є обов'язковим.");
        }

        if (request.price() == null || request.price().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceValidationException("Ціна товару повинна бути більшою за нуль.");
        }

        if (request.categoryId() == null) {
            throw new ServiceValidationException("Категорія товару є обов'язковою.");
        }

        String normalizedCode = request.code().trim();
        boolean duplicateCode = currentProductId == null
                ? productRepository.existsByCode(normalizedCode)
                : productRepository.existsByCodeAndIdNot(normalizedCode, currentProductId);
        if (duplicateCode) {
            throw new DuplicateProductCodeException("Код товару повинен бути унікальним.");
        }

        findCategory(request.categoryId());
        validateComponentAssignments(request.components());
        validateImageRequests(request.images());
    }

    private void validateComponentAssignments(List<ProductComponentRequest> componentRequests) {
        Set<Long> usedComponentIds = new LinkedHashSet<>();

        for (ProductComponentRequest componentRequest : safeList(componentRequests)) {
            validateComponentAssignment(componentRequest);

            if (!usedComponentIds.add(componentRequest.componentId())) {
                throw new ServiceValidationException("Компонент не може повторюватися в межах одного товару.");
            }
        }
    }

    private void validateComponentAssignment(ProductComponentRequest componentRequest) {
        if (componentRequest == null) {
            throw new ServiceValidationException("Дані компонента товару відсутні.");
        }

        if (componentRequest.componentId() == null) {
            throw new ServiceValidationException("Компонент товару не вказано.");
        }

        if (componentRequest.quantity() == null || componentRequest.quantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceValidationException("Кількість компонента повинна бути більшою за нуль.");
        }

        findComponent(componentRequest.componentId());
    }

    private void validateImageRequests(List<ProductImageRequest> imageRequests) {
        List<ProductImageRequest> requests = safeList(imageRequests);
        long primaryImages = requests.stream()
                .filter(ProductImageRequest::primaryImage)
                .count();

        if (primaryImages > 1) {
            throw new ServiceValidationException("Для товару дозволено лише одне основне зображення.");
        }

        for (ProductImageRequest imageRequest : requests) {
            validateImageRequest(imageRequest);
        }
    }

    private void validateImageRequest(ProductImageRequest imageRequest) {
        if (imageRequest == null) {
            throw new ServiceValidationException("Дані зображення відсутні.");
        }

        if (isBlank(imageRequest.fileName())) {
            throw new ServiceValidationException("Назва файлу зображення є обов'язковою.");
        }

        if (isBlank(imageRequest.storagePath())) {
            throw new ServiceValidationException("Шлях збереження зображення є обов'язковим.");
        }
    }

    private Category findCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new EntityNotFoundException("Категорію не знайдено."));
    }

    private Component findComponent(Long componentId) {
        return componentRepository.findById(componentId)
                .orElseThrow(() -> new EntityNotFoundException("Компонент не знайдено."));
    }

    private String normalizeText(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private boolean matchesQuery(Product product, String query) {
        if (isBlank(query)) {
            return true;
        }

        return containsValue(product.getName(), query)
                || containsValue(product.getCode(), query)
                || containsValue(product.getDescription(), query)
                || containsValue(product.getCategory().getName(), query)
                || product.getProductComponents().stream()
                .map(productComponent -> productComponent.getComponent().getName())
                .anyMatch(componentName -> containsValue(componentName, query));
    }

    private boolean matchesCategory(Product product, Long categoryId) {
        return categoryId == null || product.getCategory().getId().equals(categoryId);
    }

    private boolean matchesComponent(Product product, Long componentId) {
        if (componentId == null) {
            return true;
        }

        return product.getProductComponents().stream()
                .anyMatch(productComponent -> productComponent.getComponent().getId().equals(componentId));
    }

    private boolean containsValue(String value, String query) {
        return value != null && value.toLowerCase().contains(query);
    }

    private <T> List<T> safeList(List<T> values) {
        return values == null ? new ArrayList<>() : values;
    }
}

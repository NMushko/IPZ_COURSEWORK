package com.coursework.stockkeeper.web.form;

import com.coursework.stockkeeper.entity.Product;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ProductForm {

    @NotBlank(message = "Назва товару є обов'язковою.")
    private String name;

    @NotBlank(message = "Код товару є обов'язковим.")
    private String code;

    private String description;

    @NotNull(message = "Ціна товару є обов'язковою.")
    @DecimalMin(value = "0.01", message = "Ціна товару повинна бути більшою за нуль.")
    private BigDecimal price;

    @NotNull(message = "Категорія товару є обов'язковою.")
    private Long categoryId;

    private List<Long> componentIds = new ArrayList<>();

    private String imagePath;

    public static ProductForm fromProduct(Product product) {
        ProductForm form = new ProductForm();
        form.setName(product.getName());
        form.setCode(product.getCode());
        form.setDescription(product.getDescription());
        form.setPrice(product.getPrice());
        form.setCategoryId(product.getCategory().getId());
        form.setComponentIds(product.getProductComponents().stream()
                .map(productComponent -> productComponent.getComponent().getId())
                .toList());
        form.setImagePath(product.getImages().stream()
                .filter(image -> image.isPrimaryImage() || product.getImages().size() == 1)
                .findFirst()
                .or(() -> product.getImages().stream().findFirst())
                .map(image -> image.getStoragePath())
                .orElse(null));
        return form;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public List<Long> getComponentIds() {
        return componentIds;
    }

    public void setComponentIds(List<Long> componentIds) {
        this.componentIds = componentIds == null ? new ArrayList<>() : new ArrayList<>(componentIds);
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }
}

package com.coursework.stockkeeper.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProductRequest(
        String name,
        String code,
        String description,
        BigDecimal price,
        Long categoryId,
        List<ProductComponentRequest> components,
        List<ProductImageRequest> images
) {
}

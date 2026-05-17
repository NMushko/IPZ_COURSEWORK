package com.coursework.stockkeeper.dto;

import java.math.BigDecimal;

public record ProductComponentRequest(
        Long componentId,
        BigDecimal quantity,
        String notes
) {
}

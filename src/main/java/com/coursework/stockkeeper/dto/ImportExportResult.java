package com.coursework.stockkeeper.dto;

public record ImportExportResult(
        boolean success,
        String message,
        int processedCount,
        int failedCount
) {
}

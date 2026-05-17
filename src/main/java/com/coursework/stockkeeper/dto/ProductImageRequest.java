package com.coursework.stockkeeper.dto;

public record ProductImageRequest(
        String fileName,
        String originalFileName,
        String contentType,
        String storagePath,
        boolean primaryImage
) {
}

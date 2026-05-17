package com.coursework.stockkeeper.dto;

public record ExportFileData(
        String fileName,
        byte[] content
) {
}

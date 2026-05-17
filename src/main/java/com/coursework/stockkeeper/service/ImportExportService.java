package com.coursework.stockkeeper.service;

import com.coursework.stockkeeper.dto.ExportFileData;
import com.coursework.stockkeeper.dto.ImportExportResult;
import com.coursework.stockkeeper.entity.ImportExportOperationLog;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ImportExportService {

    ImportExportResult importProducts(MultipartFile file, String username);

    ExportFileData exportProducts(String username);

    List<ImportExportOperationLog> getRecentOperations();
}

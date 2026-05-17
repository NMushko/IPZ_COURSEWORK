package com.coursework.stockkeeper.controller;

import com.coursework.stockkeeper.dto.ExportFileData;
import com.coursework.stockkeeper.dto.ImportExportResult;
import com.coursework.stockkeeper.exception.ServiceValidationException;
import com.coursework.stockkeeper.service.ImportExportService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.ui.Model;

@Controller
@RequestMapping("/import-export")
public class ImportExportController {

    private final ImportExportService importExportService;

    public ImportExportController(ImportExportService importExportService) {
        this.importExportService = importExportService;
    }

    @GetMapping
    public String index(Model model) {
        model.addAttribute("logs", importExportService.getRecentOperations());
        return "import-export/index";
    }

    @PostMapping("/import")
    public String importProducts(
            @RequestParam("file") MultipartFile file,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {
        try {
            ImportExportResult result = importExportService.importProducts(file, authentication.getName());
            String targetAttribute = result.success() ? "successMessage" : "errorMessage";
            redirectAttributes.addFlashAttribute(targetAttribute, result.message());
        } catch (ServiceValidationException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/import-export";
    }

    @GetMapping("/export")
    public ResponseEntity<ByteArrayResource> exportProducts(Authentication authentication) {
        ExportFileData exportFileData = importExportService.exportProducts(authentication.getName());
        ByteArrayResource resource = new ByteArrayResource(exportFileData.content());

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + exportFileData.fileName() + "\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .contentLength(exportFileData.content().length)
                .body(resource);
    }
}

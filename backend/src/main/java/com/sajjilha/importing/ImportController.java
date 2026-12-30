package com.sajjilha.importing;

import com.sajjilha.ai.ScreenshotReader;
import com.sajjilha.common.ApiException;
import com.sajjilha.common.Messages;
import com.sajjilha.importing.Drafts.CourseDraft;
import com.sajjilha.security.AuthUser;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@RestController
public class ImportController {
    public record Warning(String code, String message) {
    }

    public record ImportResult(List<CourseDraft> courses, List<Warning> warnings) {
    }

    public record ImportOptions(boolean screenshots) {
    }

    private final FileImporter importer;
    private final ScreenshotReader screenshots;
    private final TesseractReader tesseract;
    private final Messages messages;

    public ImportController(FileImporter importer, ScreenshotReader screenshots, TesseractReader tesseract,
                            Messages messages) {
        this.importer = importer;
        this.screenshots = screenshots;
        this.tesseract = tesseract;
        this.messages = messages;
    }

    @GetMapping("/api/import/options")
    public ImportOptions options() {
        return new ImportOptions(screenshots.enabled() || tesseract.enabled());
    }

    @PostMapping(value = "/api/import/file", consumes = "multipart/form-data")
    public ImportResult importFile(@AuthenticationPrincipal AuthUser me,
                                   @RequestParam("file") MultipartFile file) throws IOException {
        byte[] bytes = file.getBytes();
        if (bytes.length > FileImporter.MAX_BYTES) {
            throw new ApiException(HttpStatus.CONTENT_TOO_LARGE, "FILE_TOO_LARGE");
        }
        List<CourseDraft> courses;
        if (!isImage(file.getOriginalFilename())) {
            courses = importer.read(bytes, file.getOriginalFilename());
        } else if (screenshots.enabled() || !tesseract.enabled()) {
            courses = screenshots.read(bytes, me.id()); // Claude reads better when a key is set
        } else {
            courses = tesseract.read(bytes);
        }

        List<Warning> warnings = new ArrayList<>();
        if (courses.isEmpty()) {
            warnings.add(warning("OCR_NOTHING_FOUND"));
        } else if (courses.stream().anyMatch(c -> !c.complete())) {
            warnings.add(warning("OCR_MISSING_FIELDS"));
        }
        return new ImportResult(courses, warnings);
    }

    @GetMapping("/api/import/template")
    public ResponseEntity<byte[]> template() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"sajjilha-template.xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(importer.template());
    }

    static boolean isImage(String filename) {
        String n = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg");
    }

    private Warning warning(String code) {
        return new Warning(code, messages.get("ocr." + code));
    }
}

package com.sajjilha.importing;

import com.sajjilha.common.ApiException;
import com.sajjilha.importing.Drafts.CourseDraft;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Component
public class FileImporter {
    static final int MAX_BYTES = 5 * 1024 * 1024;
    static final int MAX_ROWS = 1000;

    private final TemplateParser parser = new TemplateParser();

    public List<CourseDraft> read(byte[] bytes, String filename) {
        if (bytes == null || bytes.length == 0) {
            throw ApiException.badRequest("IMPORT_UNSUPPORTED_FILE");
        }
        if (bytes.length > MAX_BYTES) {
            throw new ApiException(HttpStatus.CONTENT_TOO_LARGE, "FILE_TOO_LARGE");
        }
        String name = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        if (name.endsWith(".csv")) {
            return parser.parse(readCsv(bytes));
        }
        if (name.endsWith(".xlsx") || name.endsWith(".xls")) {
            return parser.parse(readExcel(bytes));
        }
        throw ApiException.badRequest("IMPORT_UNSUPPORTED_FILE");
    }

    private List<List<String>> readExcel(byte[] bytes) {
        List<List<String>> rows = new ArrayList<>();
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            Sheet sheet = wb.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            for (Row row : sheet) {
                if (rows.size() >= MAX_ROWS) {
                    break;
                }
                List<String> cells = new ArrayList<>();
                for (int c = 0; c < row.getLastCellNum(); c++) {
                    cells.add(formatter.formatCellValue(row.getCell(c)));
                }
                rows.add(cells);
            }
        } catch (IOException | RuntimeException e) {
            throw ApiException.unprocessable("IMPORT_FILE_UNREADABLE");
        }
        return rows;
    }

    private List<List<String>> readCsv(byte[] bytes) {
        String text = new String(bytes, StandardCharsets.UTF_8).replace("\uFEFF", "");
        List<List<String>> rows = new ArrayList<>();
        for (String line : text.split("\\R")) {
            if (rows.size() >= MAX_ROWS) {
                break;
            }
            rows.add(Arrays.asList(line.split(",", -1)));
        }
        return rows;
    }

    public byte[] template() {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Sections");
            Row header = sheet.createRow(0);
            for (int i = 0; i < TemplateParser.COLUMNS.length; i++) {
                header.createCell(i).setCellValue(TemplateParser.COLUMNS[i][0]);
            }
            String[] example = {"CS 351", "Human-Computer Interaction", "3", "6C2", "23401", "Mon Wed",
                    "08:00", "09:50", "Dr. Sara", "Open"};
            Row row = sheet.createRow(1);
            for (int i = 0; i < example.length; i++) {
                row.createCell(i).setCellValue(example[i]);
            }
            for (int i = 0; i < example.length; i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}

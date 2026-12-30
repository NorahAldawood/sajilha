package com.sajjilha.export;

import com.sajjilha.course.CourseDtos;
import com.sajjilha.schedule.ScheduleDtos;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

@Component
public class ExcelExporter {
    public byte[] export(ExportModel m) {
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            XSSFSheet sheet = wb.createSheet(safeSheetName(m.title()));
            sheet.setRightToLeft(m.rtl());

            CellStyle head = wb.createCellStyle();
            Font bold = wb.createFont();
            bold.setBold(true);
            head.setFont(bold);
            head.setFillForegroundColor(IndexedColors.LAVENDER.getIndex());
            head.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            String[] keys = {"export.course", "export.name", "export.section", "export.crn", "export.instructor",
                    "export.credits"};
            Row title = sheet.createRow(0);
            title.createCell(0).setCellValue(m.title() + " — " + m.planName() + (m.term() == null ? "" : " — " + m.term()));
            title.getCell(0).setCellStyle(head);

            Row header = sheet.createRow(2);
            String[] cols = {m.label(keys[0]), m.label(keys[1]), m.label(keys[2]), m.label(keys[3]), m.label(keys[4]),
                    m.label(keys[5]), m.label("export.day"), m.label("export.from"), m.label("export.to")};
            for (int i = 0; i < cols.length; i++) {
                header.createCell(i).setCellValue(cols[i]);
                header.getCell(i).setCellStyle(head);
            }

            int r = 3;
            for (ScheduleDtos.ScheduleSectionDto s : m.sections()) {
                if (s.meetings().isEmpty()) {
                    r = writeRow(sheet, r, s, m.label("export.online"), "", "");
                }
                for (CourseDtos.MeetingResponse mt : s.meetings()) {
                    r = writeRow(sheet, r, s, m.days().apply(mt.day()), ExportModel.time(mt.startMinute()),
                            ExportModel.time(mt.endMinute()));
                }
            }
            if (m.sections().isEmpty()) {
                sheet.createRow(r++).createCell(0).setCellValue(m.label("export.empty"));
            }
            Row totals = sheet.createRow(r + 1);
            totals.createCell(0).setCellValue(m.label("export.totalCredits"));
            totals.getCell(0).setCellStyle(head);
            totals.createCell(5).setCellValue(m.totalCredits());

            sheet.createFreezePane(0, 3);
            for (int i = 0; i < cols.length; i++) {
                sheet.setColumnWidth(i, i == 1 ? 40 * 256 : i == 4 ? 24 * 256 : 14 * 256);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static int writeRow(XSSFSheet sheet, int r, ScheduleDtos.ScheduleSectionDto s, String day, String from,
                                String to) {
        Row row = sheet.createRow(r);
        row.createCell(0).setCellValue(s.courseCode());
        row.createCell(1).setCellValue(s.courseName());
        row.createCell(2).setCellValue(s.sectionNumber());
        row.createCell(3).setCellValue(s.crn() == null ? "" : s.crn());
        row.createCell(4).setCellValue(s.instructor() == null ? "" : s.instructor());
        row.createCell(5).setCellValue(s.creditHours());
        row.createCell(6).setCellValue(day);
        row.createCell(7).setCellValue(from);
        row.createCell(8).setCellValue(to);
        return r + 1;
    }

    static String safeSheetName(String name) {
        String s = name.replaceAll("[:\\\\/?*\\[\\]]", " ").trim();
        return s.isEmpty() ? "Schedule" : s.substring(0, Math.min(31, s.length()));
    }
}

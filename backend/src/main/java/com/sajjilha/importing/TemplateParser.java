package com.sajjilha.importing;

import com.sajjilha.common.ApiException;
import com.sajjilha.course.SectionStatus;
import com.sajjilha.importing.Drafts.CourseDraft;
import com.sajjilha.importing.Drafts.MeetingDraft;
import com.sajjilha.importing.Drafts.SectionDraft;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TemplateParser {
    // column name in English, column name in Arabic
    static final String[][] COLUMNS = {
            {"Course Code", "رمز المادة"},
            {"Course Name", "اسم المادة"},
            {"Credit Hours", "الساعات"},
            {"Section", "الشعبة"},
            {"CRN", "الرقم المرجعي"},
            {"Days", "الأيام"},
            {"Start", "البداية"},
            {"End", "النهاية"},
            {"Instructor", "المحاضر"},
            {"Status", "الحالة"},
    };

    private static final Map<String, DayOfWeek> DAYS = new HashMap<>();

    static {
        String[][] names = {
                {"SUN", "SUNDAY", "أحد", "الأحد", "احد"},
                {"MON", "MONDAY", "اثنين", "الاثنين", "إثنين"},
                {"TUE", "TUESDAY", "ثلاثاء", "الثلاثاء"},
                {"WED", "WEDNESDAY", "أربعاء", "الأربعاء", "اربعاء"},
                {"THU", "THURSDAY", "خميس", "الخميس"},
                {"FRI", "FRIDAY", "جمعة", "الجمعة"},
                {"SAT", "SATURDAY", "سبت", "السبت"},
        };
        DayOfWeek[] order = {DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY};
        for (int i = 0; i < names.length; i++) {
            for (String n : names[i]) {
                DAYS.put(n, order[i]);
            }
        }
    }

    public List<CourseDraft> parse(List<List<String>> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        int[] col = findColumns(rows.get(0));
        // Course Code, Section, Days, Start and End must be there
        for (int required : new int[]{0, 3, 5, 6, 7}) {
            if (col[required] < 0) {
                throw ApiException.unprocessable("IMPORT_TEMPLATE");
            }
        }

        Map<String, CourseBuilder> courses = new LinkedHashMap<>();
        for (int r = 1; r < rows.size(); r++) {
            List<String> row = rows.get(r);
            String code = cell(row, col[0]);
            if (code == null) {
                continue; // empty row
            }
            CourseBuilder course = courses.computeIfAbsent(code.toUpperCase(Locale.ROOT), k -> new CourseBuilder(code));
            if (course.name == null) {
                course.name = cell(row, col[1]);
            }
            if (course.credits == null) {
                course.credits = toInt(cell(row, col[2]));
            }
            course.sections.add(section(row, col));
        }

        List<CourseDraft> result = new ArrayList<>();
        for (CourseBuilder c : courses.values()) {
            result.add(c.build());
        }
        return result;
    }

    static int[] findColumns(List<String> header) {
        int[] col = new int[COLUMNS.length];
        for (int i = 0; i < COLUMNS.length; i++) {
            col[i] = -1;
            for (int c = 0; c < header.size(); c++) {
                String h = header.get(c) == null ? "" : header.get(c).trim();
                if (h.equalsIgnoreCase(COLUMNS[i][0]) || h.equals(COLUMNS[i][1])) {
                    col[i] = c;
                }
            }
        }
        return col;
    }

    private SectionDraft section(List<String> row, int[] col) {
        String number = cell(row, col[3]);
        String crn = cell(row, col[4]);
        String instructor = cell(row, col[8]);
        String status = cell(row, col[9]);
        Integer start = toMinutes(cell(row, col[6]));
        Integer end = toMinutes(cell(row, col[7]));

        List<MeetingDraft> meetings = new ArrayList<>();
        String days = cell(row, col[5]);
        if (days != null && start != null && end != null && start < end) {
            for (String d : days.split("[\\s,،/-]+")) {
                DayOfWeek day = DAYS.get(d.trim().toUpperCase(Locale.ROOT));
                if (day != null) {
                    meetings.add(new MeetingDraft(day, start, end, null));
                }
            }
        }

        List<String> missing = new ArrayList<>();
        if (number == null) {
            missing.add("sectionNumber");
        }
        if (meetings.isEmpty()) {
            missing.add("meetings");
        }
        boolean closed = status != null && (status.equalsIgnoreCase("closed") || status.equalsIgnoreCase("full")
                || status.equals("مغلقة") || status.equals("ممتلئة"));
        return new SectionDraft(number, crn, instructor, closed ? SectionStatus.CLOSED : SectionStatus.OPEN,
                meetings, Map.of(), missing, null);
    }

    static Integer toMinutes(String s) {
        if (s == null || !s.matches("\\d{1,2}:\\d{2}")) {
            return null;
        }
        String[] parts = s.split(":");
        int h = Integer.parseInt(parts[0]);
        int m = Integer.parseInt(parts[1]);
        return h < 24 && m < 60 ? h * 60 + m : null;
    }

    private static Integer toInt(String s) {
        try {
            return s == null ? null : (int) Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String cell(List<String> row, int index) {
        if (index < 0 || index >= row.size() || row.get(index) == null) {
            return null;
        }
        String s = row.get(index).trim();
        return s.isEmpty() ? null : s;
    }

    private static class CourseBuilder {
        final String code;
        String name;
        Integer credits;
        final List<SectionDraft> sections = new ArrayList<>();

        CourseBuilder(String code) {
            this.code = code;
        }

        CourseDraft build() {
            List<String> missing = new ArrayList<>();
            if (name == null) {
                missing.add("name");
            }
            if (credits == null) {
                missing.add("creditHours");
            }
            boolean complete = missing.isEmpty() && sections.stream().allMatch(s -> s.missingFields().isEmpty());
            return new CourseDraft(code, name, credits, sections, Map.of(), missing, complete);
        }
    }
}

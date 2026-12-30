package com.sajjilha.ai;

import com.sajjilha.common.ApiException;
import com.sajjilha.config.AppProperties;
import com.sajjilha.course.SectionStatus;
import com.sajjilha.importing.Drafts.CourseDraft;
import com.sajjilha.importing.Drafts.MeetingDraft;
import com.sajjilha.importing.Drafts.SectionDraft;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ScreenshotReader {
    static final int SEND_MAX_SIDE = 1568;
    static final int ACCEPT_MAX_SIDE = 6000;

    private static final String SYSTEM = """
            You read university timetables from screenshots of student registration portals, in Arabic or English.
            Extract every course and every section you can see, using the save_courses tool.
            Rules:
            - Copy course codes, section numbers and CRNs exactly as shown. Never invent a value: use null when it is not visible.
            - One meeting per day: a section on "SUN TUE 08:00-09:15" has two meetings.
            - Days are English upper case: SUNDAY, MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY.
              Arabic: الأحد=SUNDAY, الاثنين=MONDAY, الثلاثاء=TUESDAY, الأربعاء=WEDNESDAY, الخميس=THURSDAY, الجمعة=FRIDAY, السبت=SATURDAY.
              Letters: U or N = SUNDAY, M = MONDAY, T = TUESDAY, W = WEDNESDAY, R = THURSDAY.
            - Times in 24-hour HH:MM. ص = AM, م = PM. A class time from 1 to 7 without AM/PM is in the afternoon.
            - Leave out final-exam times; keep only lectures and labs.
            - status is CLOSED only when the section is shown as closed or full (مغلقة، ممتلئة، Closed, Full); otherwise OPEN.
            - creditHours is a whole number of credit hours, or null.
            """;

    private final ClaudeClient claude;
    private final int maxCallsPerHour;
    private final Clock clock;
    private final Map<Long, Deque<Instant>> calls = new ConcurrentHashMap<>();

    public ScreenshotReader(ClaudeClient claude, AppProperties props, Clock clock) {
        this.claude = claude;
        this.maxCallsPerHour = props.ai().maxCallsPerHour();
        this.clock = clock;
    }

    public boolean enabled() {
        return claude.enabled();
    }

    public List<CourseDraft> read(byte[] imageBytes, Long userId) {
        if (!enabled()) {
            throw ApiException.badRequest("AI_DISABLED");
        }
        String png = Base64.getEncoder().encodeToString(normalize(imageBytes));
        takeSlot(userId);
        List<Map<String, Object>> content = List.of(
                ClaudeClient.image("image/png", png),
                ClaudeClient.text("Extract all courses and sections from this timetable."));
        try {
            JsonNode input = claude.callTool(SYSTEM, content, "save_courses",
                    "Save the courses and sections read from the timetable.", coursesSchema(), 8000);
            return toDrafts(input.path("courses"));
        } catch (ClaudeClient.AiException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_FAILED");
        }
    }

    private void takeSlot(Long userId) {
        Instant now = clock.instant();
        Deque<Instant> mine = calls.computeIfAbsent(userId, id -> new ArrayDeque<>());
        synchronized (mine) {
            while (!mine.isEmpty() && mine.peekFirst().isBefore(now.minus(Duration.ofHours(1)))) {
                mine.pollFirst();
            }
            if (mine.size() >= maxCallsPerHour) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "AI_LIMIT", maxCallsPerHour);
            }
            mine.addLast(now);
        }
    }

    static byte[] normalize(byte[] bytes) {
        BufferedImage img;
        try (var in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = in == null ? null : ImageIO.getImageReaders(in);
            if (readers == null || !readers.hasNext()) {
                throw ApiException.badRequest("IMPORT_UNSUPPORTED_FILE");
            }
            var reader = readers.next();
            try {
                reader.setInput(in);
                if (reader.getWidth(0) > ACCEPT_MAX_SIDE || reader.getHeight(0) > ACCEPT_MAX_SIDE) {
                    throw ApiException.badRequest("IMAGE_TOO_BIG");
                }
                img = reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw ApiException.badRequest("IMPORT_UNSUPPORTED_FILE");
        }
        double scale = Math.min(1.0, (double) SEND_MAX_SIDE / Math.max(img.getWidth(), img.getHeight()));
        int w = Math.max(1, (int) Math.round(img.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(img.getHeight() * scale));
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(img, 0, 0, w, h, java.awt.Color.WHITE, null);
        g.dispose();
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        try {
            ImageIO.write(out, "png", buf);
        } catch (IOException e) {
            throw ApiException.badRequest("IMPORT_UNSUPPORTED_FILE");
        }
        return buf.toByteArray();
    }

    static Map<String, Object> coursesSchema() {
        Map<String, Object> meeting = obj(Map.of(
                "day", Map.of("type", "string", "enum", List.of("SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY",
                        "FRIDAY", "SATURDAY")),
                "start", Map.of("type", "string", "description", "HH:MM, 24-hour"),
                "end", Map.of("type", "string", "description", "HH:MM, 24-hour"),
                "location", nullable("string")), List.of("day", "start", "end"));
        Map<String, Object> section = obj(Map.of(
                "sectionNumber", nullable("string"),
                "crn", nullable("string"),
                "instructor", nullable("string"),
                "status", Map.of("type", "string", "enum", List.of("OPEN", "CLOSED")),
                "meetings", Map.of("type", "array", "items", meeting)), List.of("meetings"));
        Map<String, Object> course = obj(Map.of(
                "code", nullable("string"),
                "name", nullable("string"),
                "creditHours", nullable("integer"),
                "sections", Map.of("type", "array", "items", section)), List.of("sections"));
        return obj(Map.of("courses", Map.of("type", "array", "items", course)), List.of("courses"));
    }

    private static final Pattern CLOCK = Pattern.compile("^(\\d{1,2}):(\\d{2})$");

    static List<CourseDraft> toDrafts(JsonNode courses) {
        Map<String, CourseDraft> byKey = new LinkedHashMap<>();
        int anonymous = 0;
        for (JsonNode c : courses) {
            String code = str(c.path("code"));
            String name = str(c.path("name"));
            Integer credits = c.path("creditHours").isIntegralNumber() ? c.path("creditHours").asInt() : null;
            if (credits != null && (credits < 0 || credits > 12)) {
                credits = null;
            }
            List<SectionDraft> sections = new ArrayList<>();
            for (JsonNode s : c.path("sections")) {
                sections.add(section(s));
            }
            if (sections.isEmpty()) {
                continue;
            }
            String key = code == null ? "#" + anonymous++ : code.toUpperCase(Locale.ROOT).replaceAll("\\s+", "");
            CourseDraft before = byKey.get(key);
            if (before != null) {
                List<SectionDraft> merged = new ArrayList<>(before.sections());
                merged.addAll(sections);
                sections = merged;
                name = before.name() != null ? before.name() : name;
                credits = before.creditHours() != null ? before.creditHours() : credits;
            }
            byKey.put(key, course(code, name, credits, sections));
        }
        return List.copyOf(byKey.values());
    }

    private static SectionDraft section(JsonNode s) {
        List<MeetingDraft> meetings = new ArrayList<>();
        for (JsonNode m : s.path("meetings")) {
            DayOfWeek day = day(str(m.path("day")));
            Integer start = minutes(str(m.path("start")));
            Integer end = minutes(str(m.path("end")));
            if (day != null && start != null && end != null && start < end) {
                meetings.add(new MeetingDraft(day, start, end, str(m.path("location"))));
            }
        }
        String number = str(s.path("sectionNumber"));
        String crn = str(s.path("crn"));
        String instructor = str(s.path("instructor"));
        Map<String, Double> conf = new LinkedHashMap<>();
        List<String> missing = new ArrayList<>();
        // read by a model: likely right, but the student should still look it over
        conf.put("sectionNumber", number == null ? 0.0 : 0.9);
        conf.put("crn", crn == null ? 0.0 : 0.9);
        conf.put("meetings", meetings.isEmpty() ? 0.0 : 0.9);
        conf.put("instructor", instructor == null ? 0.0 : 0.9);
        if (number == null) {
            missing.add("sectionNumber");
        }
        if (crn == null) {
            missing.add("crn");
        }
        if (meetings.isEmpty()) {
            missing.add("meetings");
        }
        SectionStatus status = "CLOSED".equals(str(s.path("status"))) ? SectionStatus.CLOSED : SectionStatus.OPEN;
        return new SectionDraft(number, crn, instructor, status, meetings, conf, missing, null);
    }

    private static CourseDraft course(String code, String name, Integer credits, List<SectionDraft> sections) {
        Map<String, Double> conf = new LinkedHashMap<>();
        List<String> missing = new ArrayList<>();
        conf.put("code", code == null ? 0.0 : 0.9);
        conf.put("name", name == null ? 0.0 : 0.9);
        conf.put("creditHours", credits == null ? 0.0 : 0.9);
        if (code == null) {
            missing.add("code");
        }
        if (name == null) {
            missing.add("name");
        }
        if (credits == null) {
            missing.add("creditHours");
        }
        boolean complete = missing.isEmpty() && sections.stream().allMatch(s -> s.missingFields().isEmpty());
        return new CourseDraft(code, name, credits, List.copyOf(sections), conf, missing, complete);
    }

    static DayOfWeek day(String s) {
        if (s == null) {
            return null;
        }
        try {
            return DayOfWeek.valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    static Integer minutes(String s) {
        if (s == null) {
            return null;
        }
        Matcher m = CLOCK.matcher(s.trim());
        if (!m.matches()) {
            return null;
        }
        int h = Integer.parseInt(m.group(1));
        int min = Integer.parseInt(m.group(2));
        return h > 23 || min > 59 ? null : h * 60 + min;
    }

    private static String str(JsonNode n) {
        if (n == null || n.isNull() || n.isMissingNode()) {
            return null;
        }
        String s = n.asString().trim();
        return s.isEmpty() || "null".equalsIgnoreCase(s) ? null : s;
    }

    private static Map<String, Object> nullable(String type) {
        return Map.of("type", List.of(type, "null"));
    }

    private static Map<String, Object> obj(Map<String, Object> props, List<String> required) {
        return Map.of("type", "object", "properties", props, "required", required);
    }
}

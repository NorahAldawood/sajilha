package com.sajjilha.importing;

import com.sajjilha.course.SectionStatus;
import com.sajjilha.importing.Drafts.CourseDraft;
import com.sajjilha.importing.Drafts.MeetingDraft;
import com.sajjilha.importing.Drafts.SectionDraft;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TextParser {
    static final int MAX_LINES = 300;

    private static final String AMPM = "((?:am|pm|a\\.m\\.|p\\.m\\.|ص|م)(?![\\p{L}]))?";
    static final Pattern TIME_RANGE = Pattern.compile(
            "(\\d{1,2})[:.](\\d{2})\\s*" + AMPM + "\\s*-\\s*(\\d{1,2})[:.](\\d{2})\\s*" + AMPM,
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private static final Pattern LATIN_CODE = Pattern.compile("\\b([A-Z]{2,5})\\s?-?\\s?(\\d{3}[A-Z]?)\\b");
    private static final Pattern ARABIC_CODE = Pattern.compile("([\\u0621-\\u064A]{2,6})\\s?-?\\s?(\\d{3})(?!\\d)");
    private static final Set<String> NOT_A_CODE = Set.of(
            "CRN", "SEC", "ROOM", "BLDG", "HALL", "CR", "CH", "AM", "PM", "LAB", "CREDIT", "CREDITS", "TOTAL",
            "قاعة", "القاعة", "مبنى", "المبنى", "غرفة", "شعبة", "الشعبة", "ساعات", "ساعة", "معمل");

    private static final Pattern CRN_LABELLED = Pattern.compile(
            "(?:CRN|الرقم\\s*المرجعي|رقم\\s*مرجعي|المرجع)\\s*[:#.]?\\s*(\\d{4,6})", Pattern.CASE_INSENSITIVE);
    private static final Pattern FIVE_DIGITS = Pattern.compile("(?<![\\d:.])(\\d{5})(?![\\d:.])");

    private static final Pattern SECTION_LABELLED = Pattern.compile(
            "(?:\\bSec(?:tion)?\\.?|الشعبة|شعبة)\\s*[:#]?\\s*([0-9]{1,3}[A-Z]?|[A-Z][0-9]{1,3})\\b",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern CREDITS = Pattern.compile(
            "(?:(\\d{1,2})\\s*(?:Cr\\.?|Credits?|Credit\\s*Hours|CH|ساعات|ساعة)(?![\\p{L}])"
                    + "|(?:Credits?|Credit\\s*Hours|الساعات|عدد\\s*الساعات)\\s*[:#]?\\s*(\\d{1,2}))",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern INSTRUCTOR = Pattern.compile(
            "(?:Instructor|المحاضرة?|الأستاذة?)\\s*[:#]?\\s*((?:Dr\\.?\\s*|د\\.\\s*)?[\\p{L}][\\p{L} .'-]{2,40})"
                    + "|((?:Dr\\.|د\\.)\\s*[\\p{L}][\\p{L} .'-]{2,40})",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern SECTION_CREDITS_TITLE = Pattern.compile(
            "^[\\s|]*(\\d{1,3}[A-Z]?)[\\s|]+(\\d{1,2})[\\s|]+([A-Za-z][A-Za-z &'.-]{2,60}?)(?=[\\s|]+[UMTWRFS]{1,6}(?![A-Za-z])|[\\s|]*$|[\\s|]+\\d)");

    private static final Pattern STATUS_WORD = Pattern.compile(
            "\\s*\\b(?:open|closed|full)\\b.*$|\\s*(?:متاحة|مغلقة|مغلق|ممتلئة|مكتملة).*$", Pattern.CASE_INSENSITIVE);

    private static final Pattern LOCATION = Pattern.compile(
            "(?:Room|Bldg\\.?|Hall|قاعة|القاعة|مبنى|غرفة)\\s*[:#]?\\s*([\\p{L}0-9\\-]{1,12}(?:\\s?\\d{1,4})?)",
            Pattern.CASE_INSENSITIVE);

    static final Pattern CLOSED = Pattern.compile("\\b(?:closed|full)\\b|مغلقة|مغلق|مكتملة|ممتلئة",
            Pattern.CASE_INSENSITIVE);

    private static final Map<String, DayOfWeek> DAY_WORDS = new LinkedHashMap<>();
    private static final Map<Character, DayOfWeek> LATIN_LETTER_CODES = Map.of(
            'U', DayOfWeek.SUNDAY, 'M', DayOfWeek.MONDAY, 'T', DayOfWeek.TUESDAY, 'W', DayOfWeek.WEDNESDAY,
            'R', DayOfWeek.THURSDAY, 'F', DayOfWeek.FRIDAY, 'S', DayOfWeek.SATURDAY);
    private static final Map<Character, DayOfWeek> ARABIC_LETTER_CODES = Map.of(
            'ح', DayOfWeek.SUNDAY, 'ن', DayOfWeek.MONDAY, 'ث', DayOfWeek.TUESDAY, 'ر', DayOfWeek.WEDNESDAY,
            'خ', DayOfWeek.THURSDAY);

    static {
        put(DayOfWeek.SUNDAY, "sunday", "sun", "الأحد", "الاحد", "الآحد", "أحد", "احد");
        put(DayOfWeek.MONDAY, "monday", "mon", "الاثنين", "الإثنين", "الأثنين", "اثنين", "إثنين");
        put(DayOfWeek.TUESDAY, "tuesday", "tues", "tue", "الثلاثاء", "ثلاثاء");
        put(DayOfWeek.WEDNESDAY, "wednesday", "wed", "الأربعاء", "الاربعاء", "أربعاء", "اربعاء");
        put(DayOfWeek.THURSDAY, "thursday", "thurs", "thur", "thu", "الخميس", "خميس");
        put(DayOfWeek.FRIDAY, "friday", "fri", "الجمعة", "جمعة");
        put(DayOfWeek.SATURDAY, "saturday", "sat", "السبت", "سبت");
    }

    private static void put(DayOfWeek day, String... words) {
        for (String w : words) {
            DAY_WORDS.put(w, day);
        }
    }

    public List<CourseDraft> parse(List<TextLine> lines) {
        List<Record> records = new ArrayList<>();
        Record current = null;
        CourseHeader header = null;
        int processed = 0;

        for (TextLine raw : lines) {
            if (++processed > MAX_LINES) {
                break;
            }
            String line = normalize(raw.text());
            if (line.isBlank()) {
                continue;
            }
            double ocr = raw.confidence() == null ? 1.0 : Math.max(0.0, Math.min(1.0, raw.confidence() / 100.0));
            LineFields f = readLine(line);

            if (f.code != null) {
                header = new CourseHeader(f.code, f.name, f.credits, ocr);
                if (current != null && (current.code == null || !current.code.equals(f.code))) {
                    records.add(current);
                    current = null;
                }
            } else if (header != null && f.credits != null && header.credits == null) {
                header = new CourseHeader(header.code, header.name, f.credits, header.ocr);
            }

            boolean startsSection = f.crn != null || f.section != null;
            if (startsSection && current != null && (current.crn != null && f.crn != null
                    || current.section != null && f.section != null)) {
                records.add(current);
                current = null;
            }
            if (current == null && (startsSection || !f.meetings.isEmpty())) {
                current = new Record(header);
            }
            if (current == null) {
                continue;
            }
            current.absorb(f, ocr);
        }
        if (current != null) {
            records.add(current);
        }
        return group(records);
    }

    public List<CourseDraft> parseText(String text) {
        List<TextLine> lines = new ArrayList<>();
        for (String l : text.split("\\R")) {
            lines.add(new TextLine(l, null));
        }
        return parse(lines);
    }

    static String normalize(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder b = new StringBuilder(s.length());
        for (char ch : s.toCharArray()) {
            if (ch >= '\u0660' && ch <= '\u0669') {
                b.append((char) ('0' + (ch - '\u0660')));
            } else if (ch >= '\u06F0' && ch <= '\u06F9') {
                b.append((char) ('0' + (ch - '\u06F0')));
            } else if ("–—‐‑−~".indexOf(ch) >= 0) {
                b.append('-');
            } else if (ch == '：' || ch == '٫') {
                b.append(':');
            } else if (ch == '،' || ch == '|' || ch == '\t') {
                b.append(' ');
            } else if (ch == '\u200f' || ch == '\u200e' || ch == '\u0640') {
                // RTL/LTR marks and tatweel carry no meaning here
            } else {
                b.append(ch);
            }
        }
        return b.toString().replaceAll("[ ]{2,}", " ").trim();
    }

    static final class LineFields {
        String code;
        String name;
        Integer credits;
        String crn;
        double crnCertainty;
        String section;
        String instructor;
        String location;
        boolean closed;
        final List<MeetingDraft> meetings = new ArrayList<>();
        double timeCertainty = 1.0;
    }

    static LineFields readLine(String line) {
        LineFields f = new LineFields();
        String upper = line.toUpperCase(Locale.ROOT);

        // Times first, so their digits are not mistaken for CRNs or course numbers
        List<int[]> spans = new ArrayList<>();
        List<int[]> ranges = new ArrayList<>();
        Matcher tm = TIME_RANGE.matcher(line);
        while (tm.find()) {
            int[] r = toMinutes(tm);
            if (r != null) {
                ranges.add(new int[]{r[0], r[1], tm.start(), tm.end()});
                if (r[2] == 0) {
                    f.timeCertainty = Math.min(f.timeCertainty, 0.7); // am/pm was guessed
                }
            }
            spans.add(new int[]{tm.start(), tm.end()});
        }
        String withoutTimes = blank(line, spans);

        Matcher loc = LOCATION.matcher(withoutTimes);
        if (loc.find()) {
            f.location = loc.group(1).trim();
            withoutTimes = blank(withoutTimes, List.of(new int[]{loc.start(), loc.end()}));
        }

        Matcher crnL = CRN_LABELLED.matcher(withoutTimes);
        String noCrn = withoutTimes;
        if (crnL.find()) {
            f.crn = crnL.group(1);
            f.crnCertainty = 1.0;
            noCrn = blank(withoutTimes, List.of(new int[]{crnL.start(), crnL.end()}));
        }

        Matcher sec = SECTION_LABELLED.matcher(noCrn);
        if (sec.find()) {
            f.section = stripLeadingZeros(sec.group(1).toUpperCase(Locale.ROOT));
            noCrn = blank(noCrn, List.of(new int[]{sec.start(), sec.end()}));
        }

        Matcher cr = CREDITS.matcher(noCrn);
        if (cr.find()) {
            f.credits = Integer.valueOf(cr.group(1) != null ? cr.group(1) : cr.group(2));
            noCrn = blank(noCrn, List.of(new int[]{cr.start(), cr.end()}));
        }

        findCode(noCrn, f);

        if (f.crn == null) {
            String forDigits = f.code == null ? noCrn : noCrn.replace(f.code.replace(" ", ""), " ");
            Matcher five = FIVE_DIGITS.matcher(forDigits);
            if (five.find()) {
                f.crn = five.group(1);
                f.crnCertainty = 0.6;
            }
        }

        Matcher ins = INSTRUCTOR.matcher(withoutTimes);
        if (ins.find()) {
            String name = ins.group(1) != null ? ins.group(1) : ins.group(2);
            f.instructor = STATUS_WORD.matcher(name.replaceAll("[\\s|]+", " ")).replaceAll("").trim();
        }

        f.closed = CLOSED.matcher(line).find();

        if (!ranges.isEmpty()) {
            List<int[]> dayHits = findDays(line, upper);
            int prevEnd = 0;
            List<DayOfWeek> carried = List.of();
            for (int i = 0; i < ranges.size(); i++) {
                int[] r = ranges.get(i);
                List<DayOfWeek> days = daysBetween(dayHits, prevEnd, r[2]);
                if (days.isEmpty()) {
                    int nextStart = i + 1 < ranges.size() ? ranges.get(i + 1)[2] : line.length();
                    days = daysBetween(dayHits, r[3], nextStart);
                }
                if (days.isEmpty()) {
                    days = carried;
                }
                for (DayOfWeek d : days) {
                    f.meetings.add(new MeetingDraft(d, r[0], r[1], f.location));
                }
                carried = days;
                prevEnd = r[3];
            }
        }
        return f;
    }

    private static void findCode(String text, LineFields f) {
        Matcher m = LATIN_CODE.matcher(text.toUpperCase(Locale.ROOT));
        while (m.find()) {
            if (!NOT_A_CODE.contains(m.group(1)) && !isLetterDayCode(m.group(1))) {
                f.code = m.group(1) + " " + m.group(2);
                f.name = nameAfter(text, m.end());
                readColumnsAfterCode(text.substring(m.end()), f);
                return;
            }
        }
        Matcher a = ARABIC_CODE.matcher(text);
        while (a.find()) {
            if (!NOT_A_CODE.contains(a.group(1)) && !DAY_WORDS.containsKey(a.group(1))) {
                f.code = a.group(1) + " " + a.group(2);
                f.name = nameAfter(text, a.end());
                return;
            }
        }
    }

    private static void readColumnsAfterCode(String rest, LineFields f) {
        Matcher m = SECTION_CREDITS_TITLE.matcher(rest);
        if (!m.find()) {
            return;
        }
        if (f.section == null) {
            f.section = stripLeadingZeros(m.group(1).toUpperCase(Locale.ROOT));
        }
        int credits = Integer.parseInt(m.group(2));
        if (f.credits == null && credits <= 12) {
            f.credits = credits;
        }
        if (f.name == null) {
            f.name = m.group(3).trim();
        }
    }

    private static String nameAfter(String text, int from) {
        String rest = text.substring(Math.min(from, text.length()));
        Matcher m = Pattern.compile("^[\\s:\\-]*([\\p{L}][\\p{L} &'.,()-]{2,80}?)(?=\\s*(?:\\d|$|CRN|Sec|شعبة|الشعبة))",
                Pattern.CASE_INSENSITIVE).matcher(rest);
        if (!m.find()) {
            return null;
        }
        String name = m.group(1).trim();
        for (String w : name.split(" ")) {
            if (DAY_WORDS.containsKey(w.toLowerCase(Locale.ROOT))) {
                name = name.substring(0, name.indexOf(w)).trim();
                break;
            }
        }
        return name.length() >= 3 ? name : null;
    }

    private static List<int[]> findDays(String line, String upper) {
        List<int[]> hits = new ArrayList<>(); // {position, dayOrdinal}
        Matcher words = Pattern.compile("[\\p{L}]+").matcher(line);
        while (words.find()) {
            String w = words.group();
            DayOfWeek d = DAY_WORDS.get(w.toLowerCase(Locale.ROOT));
            if (d != null) {
                hits.add(new int[]{words.start(), d.ordinal()});
                continue;
            }
            String uw = upper.substring(words.start(), words.end());
            if (w.equals(uw) && isLetterDayCode(uw)) {
                for (char c : uw.toCharArray()) {
                    hits.add(new int[]{words.start(), LATIN_LETTER_CODES.get(c).ordinal()});
                }
                continue;
            }
            if (w.length() <= 5 && w.chars().allMatch(c -> ARABIC_LETTER_CODES.containsKey((char) c))
                    && w.length() == 1) { // Arabic letter codes are written spaced out: "ح ث خ"
                for (char c : w.toCharArray()) {
                    hits.add(new int[]{words.start(), ARABIC_LETTER_CODES.get(c).ordinal()});
                }
            }
        }
        return hits;
    }

    static boolean isLetterDayCode(String token) {
        if (token.isEmpty() || token.length() > 5) {
            return false;
        }
        if (token.chars().distinct().count() != token.length()) {
            return false;
        }
        for (char c : token.toCharArray()) {
            if (!LATIN_LETTER_CODES.containsKey(c)) {
                return false;
            }
        }
        return true;
    }

    private static List<DayOfWeek> daysBetween(List<int[]> hits, int from, int to) {
        List<DayOfWeek> days = new ArrayList<>();
        for (int[] h : hits) {
            if (h[0] >= from && h[0] < to) {
                DayOfWeek d = DayOfWeek.of(h[1] + 1);
                if (!days.contains(d)) {
                    days.add(d);
                }
            }
        }
        return days;
    }

    static int[] toMinutes(Matcher m) {
        int sh = Integer.parseInt(m.group(1));
        int sm = Integer.parseInt(m.group(2));
        String sap = m.group(3);
        int eh = Integer.parseInt(m.group(4));
        int em = Integer.parseInt(m.group(5));
        String eap = m.group(6);
        if (sm > 59 || em > 59 || sh > 24 || eh > 24) {
            return null;
        }
        boolean explicit = sap != null || eap != null;
        int start;
        int end;
        if (!explicit) {
            start = (sh < 7 ? sh + 12 : sh) * 60 + sm;
            end = (eh < 7 ? eh + 12 : eh) * 60 + em;
        } else {
            end = (eap != null ? to24(eh, eap) : eh) * 60 + em;
            if (sap != null) {
                start = to24(sh, sap) * 60 + sm;
            } else {
                start = to24(sh, eap) * 60 + sm;
                if (start >= end) {
                    start = to24(sh, "am") * 60 + sm;
                }
            }
        }
        if (end <= start && end < 12 * 60) {
            end += 12 * 60; // "11:30 am - 1:00" → 13:00
        }
        if (start >= end || end > 24 * 60) {
            return null;
        }
        return new int[]{start, end, explicit ? 1 : 0};
    }

    private static boolean isPm(String ap) {
        String a = ap.toLowerCase(Locale.ROOT);
        return a.startsWith("p") || a.equals("م");
    }

    private static int to24(int hour, String ap) {
        if (ap == null) {
            return hour;
        }
        if (isPm(ap)) {
            return hour % 12 + 12;
        }
        return hour % 12;
    }

    private static String blank(String s, List<int[]> spans) {
        char[] chars = s.toCharArray();
        for (int[] sp : spans) {
            for (int i = sp[0]; i < sp[1] && i < chars.length; i++) {
                chars[i] = ' ';
            }
        }
        return new String(chars);
    }

    private static String stripLeadingZeros(String s) {
        String r = s.replaceFirst("^0+(?=.)", "");
        return r.isEmpty() ? s : r;
    }

    private record CourseHeader(String code, String name, Integer credits, double ocr) {
    }

    private static final class Record {
        final String code;
        final String name;
        final Integer credits;
        final double headerOcr;
        String crn;
        double crnConf;
        String section;
        double sectionConf;
        String instructor;
        double instructorConf;
        boolean closed;
        final List<MeetingDraft> meetings = new ArrayList<>();
        double meetingConf = 1.0;

        Record(CourseHeader h) {
            this.code = h == null ? null : h.code();
            this.name = h == null ? null : h.name();
            this.credits = h == null ? null : h.credits();
            this.headerOcr = h == null ? 0 : h.ocr();
        }

        void absorb(LineFields f, double ocr) {
            if (crn == null && f.crn != null) {
                crn = f.crn;
                crnConf = f.crnCertainty * ocr;
            }
            if (section == null && f.section != null) {
                section = f.section;
                sectionConf = ocr;
            }
            if (instructor == null && f.instructor != null) {
                instructor = f.instructor;
                instructorConf = 0.6 * ocr;
            }
            closed |= f.closed;
            for (MeetingDraft m : f.meetings) {
                if (!meetings.contains(m)) {
                    meetings.add(m);
                }
            }
            if (!f.meetings.isEmpty()) {
                meetingConf = Math.min(meetingConf, f.timeCertainty * ocr);
            }
        }
    }

    private static List<CourseDraft> group(List<Record> records) {
        Map<String, List<Record>> byCode = new LinkedHashMap<>();
        for (Record r : records) {
            if (r.crn == null && r.section == null && r.meetings.isEmpty()) {
                continue; // noise
            }
            byCode.computeIfAbsent(r.code == null ? "" : r.code, k -> new ArrayList<>()).add(r);
        }
        List<CourseDraft> drafts = new ArrayList<>();
        for (Map.Entry<String, List<Record>> e : byCode.entrySet()) {
            List<Record> recs = e.getValue();
            Record first = recs.get(0);
            List<SectionDraft> sections = new ArrayList<>();
            for (Record r : recs) {
                List<String> missing = new ArrayList<>();
                Map<String, Double> conf = new LinkedHashMap<>();
                String number = r.section;
                if (number == null) {
                    missing.add("sectionNumber");
                    conf.put("sectionNumber", 0.0);
                } else {
                    conf.put("sectionNumber", round(r.sectionConf));
                }
                if (r.crn == null) {
                    missing.add("crn");
                    conf.put("crn", 0.0);
                } else {
                    conf.put("crn", round(r.crnConf));
                }
                if (r.meetings.isEmpty()) {
                    missing.add("meetings");
                    conf.put("meetings", 0.0);
                } else {
                    conf.put("meetings", round(r.meetingConf));
                }
                conf.put("instructor", r.instructor == null ? 0.0 : round(r.instructorConf));
                sections.add(new SectionDraft(number, r.crn, r.instructor,
                        r.closed ? SectionStatus.CLOSED : SectionStatus.OPEN, List.copyOf(r.meetings), conf, missing, null));
            }
            String code = e.getKey().isEmpty() ? null : e.getKey();
            Map<String, Double> conf = new LinkedHashMap<>();
            List<String> missing = new ArrayList<>();
            conf.put("code", code == null ? 0.0 : round(first.headerOcr * 0.9));
            conf.put("name", first.name == null ? 0.0 : round(first.headerOcr * 0.5));
            conf.put("creditHours", first.credits == null ? 0.0 : round(first.headerOcr * 0.8));
            if (code == null) {
                missing.add("code");
            }
            if (first.name == null) {
                missing.add("name");
            }
            if (first.credits == null) {
                missing.add("creditHours");
            }
            boolean complete = missing.isEmpty() && sections.stream().allMatch(s -> s.missingFields().isEmpty());
            drafts.add(new CourseDraft(code, first.name, first.credits, sections, conf, missing, complete));
        }
        return drafts;
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }
}

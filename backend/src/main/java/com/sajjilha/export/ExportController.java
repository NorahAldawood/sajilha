package com.sajjilha.export;

import com.sajjilha.common.ApiException;
import com.sajjilha.common.Messages;
import com.sajjilha.plan.Plan;
import com.sajjilha.schedule.SavedSchedule;
import com.sajjilha.schedule.ScheduleDtos;
import com.sajjilha.schedule.ScheduleService;
import com.sajjilha.security.AuthUser;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

@RestController
public class ExportController {
    private final ScheduleService schedules;
    private final ExcelExporter excel;
    private final Messages messages;

    public ExportController(ScheduleService schedules, ExcelExporter excel, Messages messages) {
        this.schedules = schedules;
        this.excel = excel;
        this.messages = messages;
    }

    @GetMapping("/api/schedules/{scheduleId}/export/{format}")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> export(@PathVariable Long scheduleId, @PathVariable String format,
                                         @AuthenticationPrincipal AuthUser me) {
        SavedSchedule saved = schedules.requireOwned(scheduleId, me);
        ExportModel model = model(saved);
        return switch (format) {
            case "xlsx" -> file(excel.export(model), scheduleId, "xlsx",
                    MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            default -> throw ApiException.badRequest("EXPORT_FORMAT");
        };
    }

    ExportModel model(SavedSchedule saved) {
        Plan plan = saved.getPlan();
        Locale locale = LocaleContextHolder.getLocale();
        ScheduleDtos.SavedScheduleDto dto = schedules.toDto(saved, plan);
        int credits = dto.sections().stream().mapToInt(ScheduleDtos.ScheduleSectionDto::creditHours).sum();
        return new ExportModel(messages.get("export.title"), plan.getName() + " — " + saved.getLabel(),
                plan.getTerm(), "ar".equals(locale.getLanguage()),
                dto.sections(), credits, messages::get, d -> messages.day(d, locale));
    }

    private static ResponseEntity<byte[]> file(byte[] bytes, long id, String ext, MediaType type) {
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("sajjilha-schedule-" + id + "." + ext).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(bytes);
    }
}

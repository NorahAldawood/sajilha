package com.sajjilha.common;

import com.sajjilha.engine.model.Reason;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;

import java.time.DayOfWeek;
import java.util.Locale;

@Component
public class Messages {
    private final MessageSource messageSource;
    private final LocaleResolver localeResolver;

    public Messages(MessageSource messageSource, LocaleResolver localeResolver) {
        this.messageSource = messageSource;
        this.localeResolver = localeResolver;
    }

    public String forRequest(jakarta.servlet.http.HttpServletRequest request, String key, Object... args) {
        return messageSource.getMessage(key, plain(args), key, localeResolver.resolveLocale(request));
    }

    public String get(String key, Object... args) {
        return messageSource.getMessage(key, plain(args), key, LocaleContextHolder.getLocale());
    }

    static Object[] plain(Object[] args) {
        if (args == null) {
            return null;
        }
        Object[] out = new Object[args.length];
        for (int i = 0; i < args.length; i++) {
            out[i] = args[i] instanceof Number n ? String.valueOf(n) : args[i];
        }
        return out;
    }

    public String reason(Reason reason) {
        return reason(reason, LocaleContextHolder.getLocale());
    }

    public String reason(Reason reason, Locale locale) {
        Object[] args = reason.args().stream()
                .map(a -> a instanceof String s && isDayName(s) ? day(DayOfWeek.valueOf(s), locale)
                        : a instanceof Number n ? String.valueOf(n) : a)
                .toArray();
        return messageSource.getMessage("reason." + reason.code(), args, reason.code(), locale);
    }

    public String day(DayOfWeek day, Locale locale) {
        return messageSource.getMessage("day." + day.name(), null, day.name(), locale);
    }

    private static boolean isDayName(String s) {
        for (DayOfWeek d : DayOfWeek.values()) {
            if (d.name().equals(s)) {
                return true;
            }
        }
        return false;
    }
}

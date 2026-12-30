package com.sajjilha.engine.model;

import java.util.List;

public record Reason(String code, List<Object> args) {
    public Reason {
        args = args == null ? List.of() : List.copyOf(args);
    }

    public static Reason of(String code, Object... args) {
        return new Reason(code, List.of(args));
    }
}

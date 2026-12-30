package com.sajjilha.engine;

import com.sajjilha.engine.model.Reason;

public class EngineLimitException extends RuntimeException {
    private final transient Reason reason;

    public EngineLimitException(Reason reason) {
        super(reason.code() + " " + reason.args());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}

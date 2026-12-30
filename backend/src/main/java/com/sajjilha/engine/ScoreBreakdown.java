package com.sajjilha.engine;

import com.sajjilha.engine.model.Reason;

import java.util.List;

public record ScoreBreakdown(int total, List<Component> components) {
    public ScoreBreakdown {
        components = List.copyOf(components);
    }

    public record Component(String factor, double points, int maxPoints, Reason explanation) {
    }
}

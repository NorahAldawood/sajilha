package com.sajjilha.engine;

import com.sajjilha.engine.model.Placement;
import com.sajjilha.engine.model.Reason;

import java.util.List;

public record GenerationResult(List<List<Placement>> schedules, boolean truncated, List<Reason> reasons) {
    public GenerationResult {
        schedules = List.copyOf(schedules);
        reasons = List.copyOf(reasons);
    }
}

package com.sajjilha.config;

import com.sajjilha.engine.AlternativeFinder;
import com.sajjilha.engine.GenerationLimits;
import com.sajjilha.engine.PreferenceScorer;
import com.sajjilha.engine.ScheduleAnalyzer;
import com.sajjilha.engine.ScheduleGenerator;
import com.sajjilha.engine.ScheduleRanker;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EngineConfig {
    @Bean
    ScheduleAnalyzer scheduleAnalyzer() {
        return new ScheduleAnalyzer();
    }

    @Bean
    PreferenceScorer preferenceScorer() {
        return new PreferenceScorer();
    }

    @Bean
    ScheduleGenerator scheduleGenerator() {
        return new ScheduleGenerator();
    }

    @Bean
    ScheduleRanker scheduleRanker(ScheduleAnalyzer analyzer, PreferenceScorer scorer) {
        return new ScheduleRanker(analyzer, scorer);
    }

    @Bean
    AlternativeFinder alternativeFinder(ScheduleAnalyzer analyzer, PreferenceScorer scorer) {
        return new AlternativeFinder(analyzer, scorer);
    }

    @Bean
    GenerationLimits generationLimits(AppProperties props) {
        return new GenerationLimits(props.engine().maxCourses(), props.engine().maxResults(), props.engine().maxMillis());
    }
}

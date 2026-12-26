package io.trellis.assessment.application.questionset.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param page starts at 0
 * @param total the lines that match the filters
 * @param subjects every subject shared with the caller, for the filter
 */
public record SharedQuestionSetPageView(
    @NotNull List<SharedQuestionSetView> items,
    int page,
    int size,
    long total,
    @NotNull List<String> subjects) {}

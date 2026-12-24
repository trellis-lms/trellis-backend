package io.trellis.assessment.application.grading.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** The grades of one paper, newest first. */
public record GradeHistoryView(@NotNull List<GradeEntryView> items) {}

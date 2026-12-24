package io.trellis.assessment.application.gradebook.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/** Every row of the filters, for the file the browser writes. */
public record GradebookExportView(
    @NotNull String teacherName,
    @NotNull Instant exportedAt,
    @NotNull List<GradebookRowView> rows) {}

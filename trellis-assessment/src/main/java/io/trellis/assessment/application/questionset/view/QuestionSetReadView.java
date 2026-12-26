package io.trellis.assessment.application.questionset.view;

import io.trellis.assessment.api.dto.AccessPath;
import io.trellis.assessment.application.attempt.view.AttemptSectionView;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** An exam read by someone who may not change it: never an answer key or an explanation. */
public record QuestionSetReadView(
    @NotNull String id,
    @NotNull String title,
    String description,
    String subject,
    int questionCount,
    @NotNull BigDecimal totalPoints,
    @NotNull Instant savedAt,
    String ownerName,
    @NotNull List<AccessPath> accessPaths,
    @NotNull List<AttemptSectionView> sections) {}

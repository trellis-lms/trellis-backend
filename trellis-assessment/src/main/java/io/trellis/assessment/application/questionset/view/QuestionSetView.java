package io.trellis.assessment.application.questionset.view;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * The owner's view of one exam revision, answer keys included.
 *
 * @param bankId the bank the exam is filed in now
 */
public record QuestionSetView(
    @NotNull String id,
    @NotNull String bankId,
    int revision,
    @NotNull String title,
    String description,
    String subject,
    String essayRubricLabel,
    int questionCount,
    @NotNull BigDecimal totalPoints,
    @NotNull List<QuestionSetSectionView> sections,
    @NotNull Instant savedAt) {}

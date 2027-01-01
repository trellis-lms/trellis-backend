package io.trellis.assessment.application.selfstudy.view;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

/** {@code score} is out of ten; null while open, or when nothing could be marked. */
public record MockExamListItemView(
    @NotNull String id,
    @NotNull Instant startedAt,
    Instant submittedAt,
    @NotNull int questionCount,
    BigDecimal score,
    Integer rightCount,
    Integer markedCount) {}

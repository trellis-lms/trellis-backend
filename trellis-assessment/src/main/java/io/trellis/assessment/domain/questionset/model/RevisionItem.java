package io.trellis.assessment.domain.questionset.model;

import java.math.BigDecimal;

/** Where one question revision sits in an exam revision, and what it is worth there. */
public record RevisionItem(
    int sectionPosition,
    int position,
    Long questionId,
    Long questionRevisionId,
    BigDecimal points) {}

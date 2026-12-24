package io.trellis.assessment.domain.grading.model;

import java.math.BigDecimal;

/**
 * What the teacher sets on one question.
 *
 * @param feedback the comment the question now has; null or blank for none
 */
public record ScoreChange(String questionRevisionId, BigDecimal points, String feedback) {}

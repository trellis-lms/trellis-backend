package io.trellis.assessment.web.rest.dto.grading;

import java.math.BigDecimal;

/** The points and comment one question now has. */
public record GradeItemRequest(String questionRevisionId, BigDecimal points, String feedback) {}

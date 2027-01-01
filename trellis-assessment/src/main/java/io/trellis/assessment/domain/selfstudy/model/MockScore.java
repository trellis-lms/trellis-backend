package io.trellis.assessment.domain.selfstudy.model;

import java.math.BigDecimal;

/**
 * @param points out of ten; null when no question of the exam can be marked by a machine
 * @param right questions answered wholly right
 * @param marked questions a machine marked
 */
public record MockScore(BigDecimal points, int right, int marked) {}

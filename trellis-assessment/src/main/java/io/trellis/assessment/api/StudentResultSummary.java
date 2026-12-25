package io.trellis.assessment.api;

import java.util.List;

/**
 * @param handedIn exams with a handed-in paper
 * @param waiting those with nothing released yet
 * @param averageShare the mean of score over maximum of the released scores, 0 to 1; null without
 *     one
 * @param latest newest hand-in first
 */
public record StudentResultSummary(
    long handedIn, long waiting, Double averageShare, List<HomeResult> latest) {}

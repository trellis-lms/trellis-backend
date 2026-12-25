package io.trellis.assessment.application.livechallenge.usecase.authoring;

import io.trellis.assessment.domain.livechallenge.model.LiveRules;

/**
 * @param confirmExamInUse the teacher accepts that an exam in a scheduled or open round shows its
 *     answers to the class
 */
public record CreateLiveChallengeCommand(
    String classId, String examId, LiveRules rules, boolean confirmExamInUse) {}

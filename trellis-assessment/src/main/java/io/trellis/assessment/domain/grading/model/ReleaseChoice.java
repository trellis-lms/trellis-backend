package io.trellis.assessment.domain.grading.model;

/**
 * One paper the teacher releases, as they saw it.
 *
 * @param attemptId the student's newest handed-in paper
 * @param gradeNumber its current grade
 */
public record ReleaseChoice(String studentId, String attemptId, Integer gradeNumber) {}

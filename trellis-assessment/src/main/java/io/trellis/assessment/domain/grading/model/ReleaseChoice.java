package io.trellis.assessment.domain.grading.model;

/**
 * One paper the teacher releases, as they saw it.
 *
 * @param studentId the student whose paper it is; null for a guest's
 * @param guestId the guest whose paper it is; null for a student's
 * @param attemptId the newest handed-in paper of that seat
 * @param gradeNumber its current grade
 */
public record ReleaseChoice(
    String studentId, String guestId, String attemptId, Integer gradeNumber) {}

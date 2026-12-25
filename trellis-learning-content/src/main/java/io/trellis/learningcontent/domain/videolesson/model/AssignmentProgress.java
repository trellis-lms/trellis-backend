package io.trellis.learningcontent.domain.videolesson.model;

import java.time.Instant;

/**
 * A student's work on an assignment, present once they have done anything.
 *
 * @param completedAt when the last assigned step was done, or null
 */
public record AssignmentProgress(Long assignmentId, Long studentId, Instant completedAt) {}

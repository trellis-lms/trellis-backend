package io.trellis.learningcontent.domain.videolesson.model;

import io.trellis.learningcontent.domain.videolesson.value.RosterStatus;
import java.time.Instant;

/**
 * A line of an assignment's roster.
 *
 * @param classId the first of the assignment's classes the student is in; null for a former member
 * @param formerMember in none of the classes any more, listed because work was done
 * @param completedAt when the last assigned step was done, or null
 */
public record AssignedStudent(
    Long studentId, Long classId, boolean formerMember, RosterStatus status, Instant completedAt) {}

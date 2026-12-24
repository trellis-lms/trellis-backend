package io.trellis.learningcontent.domain.videolesson.model;

import java.time.Instant;
import java.util.List;

/** A reminder a teacher sent about one assignment. */
public record AssignmentReminder(
    Long id,
    Long assignmentId,
    String text,
    Long sentBy,
    Instant sentAt,
    List<Long> recipientIds) {}

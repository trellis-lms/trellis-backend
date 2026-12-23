package io.trellis.classroom.api;

import java.time.Instant;

/** A student's active place in a class, and since when. */
public record ClassMembership(Long classId, Long studentId, Instant joinedAt) {}

package io.trellis.classroom.application.teachingclass.view;

import java.time.Instant;

/** A member row before names are added. */
public record MemberRecord(Long studentId, Instant joinedAt, Instant removedAt) {}

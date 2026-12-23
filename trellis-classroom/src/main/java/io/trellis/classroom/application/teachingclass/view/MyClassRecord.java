package io.trellis.classroom.application.teachingclass.view;

import java.time.Instant;

/** A class the student is in, before the teacher's name is added. */
public record MyClassRecord(
    Long classId,
    String name,
    String description,
    Long ownerId,
    boolean archived,
    Instant joinedAt,
    long studentCount) {}

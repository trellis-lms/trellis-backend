package io.trellis.classroom.application.classpost.view;

import java.time.Instant;

/** A published post before the names a student sees are added. */
public record PublishedPostRecord(
    Long id,
    Long classId,
    Long authorId,
    String title,
    String body,
    boolean pinned,
    Instant publishedAt,
    Instant editedAt) {}

package io.trellis.classroom.api;

/** Who teaches a class and whether it is archived; archived classes stay readable. */
public record ClassHead(Long classId, Long ownerId, String name, boolean archived) {}

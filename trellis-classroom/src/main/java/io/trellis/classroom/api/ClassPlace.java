package io.trellis.classroom.api;

/** A class a student is or has been in, and whether they are in it now. */
public record ClassPlace(Long classId, boolean active) {}

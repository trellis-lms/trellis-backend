package io.trellis.classroom.application.teachingclass.port;

/**
 * Which of a teacher's classes a list shows.
 *
 * @param archived archived classes instead of active ones
 * @param query part of the name, or null
 */
public record ClassFilter(boolean archived, String query) {}

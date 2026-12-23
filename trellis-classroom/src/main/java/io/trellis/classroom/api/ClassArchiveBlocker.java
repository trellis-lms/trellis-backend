package io.trellis.classroom.api;

/**
 * Open work that keeps a class from being archived, as the teacher should see it.
 *
 * @param kind what it is, named by the module that owns it ({@code EXAM_ROUND}, {@code
 *     VIDEO_ASSIGNMENT})
 * @param name its title, for the teacher
 * @param targetId the id of that work, so the web can link to it
 */
public record ClassArchiveBlocker(String kind, String name, String targetId) {}

package io.trellis.classroom.api;

import java.util.List;

/**
 * Students whose notices name the same class.
 *
 * @param className or null when these students are in none of the classes asked about
 */
public record ClassAudience(String className, List<Long> studentIds) {}

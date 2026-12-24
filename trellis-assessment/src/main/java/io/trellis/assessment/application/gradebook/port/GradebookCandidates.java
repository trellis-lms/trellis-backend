package io.trellis.assessment.application.gradebook.port;

import java.util.Set;

/**
 * Where the students of a teacher's rounds come from.
 *
 * @param classIds the classes of the class rounds
 * @param studentIds the chosen students, and whoever a class round keeps a participant row for
 */
public record GradebookCandidates(Set<Long> classIds, Set<Long> studentIds) {}

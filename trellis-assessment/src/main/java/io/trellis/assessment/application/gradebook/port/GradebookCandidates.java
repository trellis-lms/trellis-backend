package io.trellis.assessment.application.gradebook.port;

import io.trellis.assessment.domain.round.model.Taker;
import java.util.Set;

/**
 * Where the seats of a teacher's rounds come from.
 *
 * @param classIds the classes of the class rounds
 * @param seats the chosen students, and whoever a participant row adds to a round
 */
public record GradebookCandidates(Set<Long> classIds, Set<Taker> seats) {}

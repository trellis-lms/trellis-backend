package io.trellis.assessment.domain.round.model;

import io.trellis.assessment.api.dto.RoundRelease;

/**
 * When each part of a result may be released to the student.
 *
 * @param marks whether each question was answered right, partly or wrong; null only in settings a
 *     teacher sent without it, before they are completed
 */
public record RoundReleaseRules(
    RoundRelease score,
    RoundRelease responses,
    RoundRelease answers,
    RoundRelease explanations,
    RoundRelease marks) {
  public RoundReleaseRules withMarks(final RoundRelease next) {
    return new RoundReleaseRules(score, responses, answers, explanations, next);
  }
}

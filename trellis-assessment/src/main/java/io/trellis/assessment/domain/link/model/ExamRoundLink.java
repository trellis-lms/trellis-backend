package io.trellis.assessment.domain.link.model;

import io.trellis.common.id.ShortCode;

/**
 * One code a round was ever given. A round has one current code; a replaced one stays, off, and
 * still says which round it was for.
 *
 * @param enabled whether it lets new people in; never true for a replaced code
 */
public record ExamRoundLink(Long id, Long roundId, ShortCode code, boolean enabled) {

  public ExamRoundLink switched(final boolean next) {
    return new ExamRoundLink(id, roundId, code, next);
  }
}

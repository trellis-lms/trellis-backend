package io.trellis.assessment.domain.link.model;

import io.trellis.assessment.domain.round.model.Taker;
import java.time.Instant;

/** A person who sits a round without an account, as far as their key has to be judged. */
public record Guest(Long id, Long roundId, String name, Instant lastSeenAt) {
  public Taker taker() {
    return Taker.guest(id);
  }

  /** Without the name, which never reaches a log. */
  @Override
  public String toString() {
    return "Guest[id=" + id + ", roundId=" + roundId + "]";
  }
}

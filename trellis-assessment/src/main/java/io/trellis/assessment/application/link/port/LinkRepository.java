package io.trellis.assessment.application.link.port;

import io.trellis.assessment.domain.link.model.ExamRoundLink;
import io.trellis.common.id.ShortCode;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;

/** The public codes of rounds. Writes are made under the round's row lock. */
public interface LinkRepository {
  /** The code the round has now, or empty when it never had one. */
  Optional<ExamRoundLink> currentOf(Long roundId);

  /**
   * The round a code was issued for, without reading the link itself: for a caller that locks the
   * round first and reads the link afterwards. A code never moves to another round.
   */
  Optional<Long> roundIdOf(ShortCode code);

  /** Any code ever issued, replaced ones too. */
  Optional<ExamRoundLink> findByCode(ShortCode code);

  /** Empty when the code was ever issued before; nothing is stored then. */
  Optional<ExamRoundLink> create(
      Long roundId, ShortCode code, boolean enabled, Long createdBy, Instant now);

  void setEnabled(Long id, boolean enabled);

  /** Switches the code off for good; the round needs a new one. */
  void retire(Long id, Instant now);

  /** The rounds among the ids whose current code is on. */
  Set<Long> roundsWithLinkOn(Collection<Long> roundIds);
}

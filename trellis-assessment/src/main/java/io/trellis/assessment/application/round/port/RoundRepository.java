package io.trellis.assessment.application.round.port;

import io.trellis.assessment.application.round.view.ParticipantCounts;
import io.trellis.assessment.domain.round.model.ExamRound;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface RoundRepository {
  /** Stores the round with its audience and returns it with its id. */
  ExamRound create(ExamRound round);

  Optional<ExamRound> findById(Long id);

  /** Holds the round against every other command until the transaction ends. */
  Optional<ExamRound> lockById(Long id);

  /** Writes only if the stored version is the one before {@code next}'s. */
  void update(ExamRound next);

  void replaceAudience(ExamRound round);

  /** The students with a participant row, by round. */
  Map<Long, Set<Long>> participantIdsOf(Collection<Long> roundIds);

  ParticipantCounts participantCountsOf(Long roundId);

  /** The rounds among the ids in the order given. */
  List<ExamRound> findAllById(Collection<Long> ids);
}

package io.trellis.assessment.application.grading.usecase;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.grading.support.AttemptScoring;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.common.aop.DistributedLock;
import io.trellis.common.context.RequestContext;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Marks papers that were handed in without a grade, which only those from before marking are. The
 * answer key is encrypted, so no migration can do it.
 */
@Service
@RequiredArgsConstructor
public class ScoreOlderAttemptsUseCase {
  static final String LOCK_KEY = "'exam-attempt-scoring'";

  private final AttemptRepository attemptRepository;
  private final RoundRepository roundRepository;
  private final AttemptScoring scoring;

  @Value("${trellis.assessment.rounds.batch-size:50}")
  private int batchSize;

  /** True when the batch was full, so more papers may be waiting. */
  @DistributedLock(key = LOCK_KEY, leaseFor = "PT5M")
  @Transactional
  @Observed(name = "attempt.score-older")
  public boolean execute(final RequestContext ctx) {
    final List<ExamAttempt> unscored = attemptRepository.lockUnscored(batchSize);
    final Map<Long, ExamRound> rounds =
        roundRepository
            .findAllById(unscored.stream().map(ExamAttempt::roundId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(ExamRound::id, Function.identity()));
    scoring.older(
        unscored.stream()
            .map(attempt -> new AttemptScoring.Sheet(rounds.get(attempt.roundId()), attempt))
            .toList());
    return unscored.size() == batchSize;
  }
}

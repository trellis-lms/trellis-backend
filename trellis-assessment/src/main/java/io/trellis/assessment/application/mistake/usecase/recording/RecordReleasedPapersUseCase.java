package io.trellis.assessment.application.mistake.usecase.recording;

import io.micrometer.observation.annotation.Observed;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.grading.port.GradeRepository;
import io.trellis.assessment.application.mistake.port.MistakeStore;
import io.trellis.assessment.application.mistake.support.MistakeRecorder;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.domain.grading.model.ExamGrade;
import io.trellis.assessment.domain.grading.model.ExamRelease;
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
 * Puts papers released before the notebook existed into it. The answer key is encrypted, so no
 * migration can do it.
 */
@Service
@RequiredArgsConstructor
public class RecordReleasedPapersUseCase {
  static final String LOCK_KEY = "'mistake-released-papers'";

  private final MistakeStore store;
  private final MistakeRecorder recorder;
  private final AttemptRepository attemptRepository;
  private final RoundRepository roundRepository;
  private final GradeRepository gradeRepository;

  @Value("${trellis.assessment.rounds.batch-size:50}")
  private int batchSize;

  /** True when the batch was full, so more papers may be waiting. */
  @DistributedLock(key = LOCK_KEY, leaseFor = "PT5M")
  @Transactional
  @Observed(name = "mistake.record-released")
  public boolean execute(final RequestContext ctx) {
    final List<Long> waiting = store.unrecordedAttempts(batchSize);
    final Map<Long, ExamRelease> releases =
        gradeRepository.latestReleasesOf(waiting).stream()
            .collect(Collectors.toMap(ExamRelease::attemptId, Function.identity()));
    final Map<Long, ExamGrade> grades =
        gradeRepository
            .gradesById(releases.values().stream().map(ExamRelease::gradeId).toList())
            .stream()
            .collect(Collectors.toMap(ExamGrade::id, Function.identity()));
    for (final Long attemptId : waiting) {
      final ExamRelease release = releases.get(attemptId);
      recorder.released(
          roundRepository
              .findById(attemptRepository.lockById(attemptId).orElseThrow().roundId())
              .orElseThrow(),
          grades.get(release.gradeId()),
          release);
    }
    return waiting.size() == batchSize;
  }
}

package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.domain.livechallenge.model.LiveSubmission;
import io.trellis.common.context.RequestContext;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Stores a batch of answers. The room confirms only what this returns, after it committed. */
@Service
@RequiredArgsConstructor
public class StoreLiveAnswersUseCase {
  private final LiveChallengeRepository repository;

  @Transactional
  public List<LiveSubmission> execute(
      final RequestContext ctx,
      final Long id,
      final long epoch,
      final int position,
      final List<LiveSubmission> answers) {
    final List<LiveSubmission> stored = repository.store(id, epoch, position, answers);
    if (stored.size() < answers.size()
        && repository.findById(id).filter(room -> room.epoch() == epoch).isEmpty()) {
      throw AssessmentErrors.liveRoomLost(id);
    }
    return stored;
  }
}

package io.trellis.assessment.application.livechallenge.usecase.room;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.common.context.RequestContext;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Keeps the record of when the teacher was last there. */
@Service
@RequiredArgsConstructor
public class MarkLiveTeacherSeenUseCase {
  private final LiveChallengeRepository repository;
  private final Clock clock;

  @Transactional
  public void execute(final RequestContext ctx, final Long id, final long epoch) {
    if (!repository.teacherSeen(id, epoch, clock.instant())) {
      throw AssessmentErrors.liveRoomLost(id);
    }
  }
}

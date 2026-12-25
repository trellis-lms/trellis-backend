package io.trellis.assessment.application.livechallenge.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.application.support.Caller;
import io.trellis.assessment.domain.livechallenge.model.LiveChallenge;
import io.trellis.common.context.RequestContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveChallengeLoader {
  private final LiveChallengeRepository repository;

  public LiveChallenge require(final String id) {
    return Caller.parseId(id)
        .flatMap(repository::findById)
        .orElseThrow(() -> AssessmentErrors.liveChallengeNotFound(id));
  }

  public LiveChallenge requireOwned(final RequestContext ctx, final String id) {
    final Long ownerId = Caller.ownerId(ctx);
    final LiveChallenge room = require(id);
    if (!room.ownerId().equals(ownerId)) {
      throw AssessmentErrors.liveChallengeNotFound(id);
    }
    return room;
  }
}

package io.trellis.assessment.infrastructure.messaging;

import io.trellis.assessment.application.livechallenge.runtime.LiveRooms;
import io.trellis.assessment.application.livechallenge.usecase.room.ExpireLiveChallengesUseCase;
import io.trellis.common.context.RequestContext;
import io.trellis.platform.persistence.ConditionalOnServingApp;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Ends abandoned rooms, so that one cannot keep its class from the next. */
@Component
@ConditionalOnProperty(
    prefix = "trellis.assessment.live-challenge",
    name = "sweep-enabled",
    havingValue = "true",
    matchIfMissing = true)
@ConditionalOnServingApp
@RequiredArgsConstructor
public class LiveChallengeExpiryWorker {
  private static final String COMPONENT = "live-challenge-expiry";

  private final ExpireLiveChallengesUseCase expire;
  private final LiveRooms rooms;
  private final Clock clock;

  @Scheduled(fixedDelayString = "${trellis.assessment.live-challenge.sweep-interval:PT1M}")
  public void sweep() {
    expire.execute(RequestContext.system(COMPONENT, clock), rooms.held());
  }
}

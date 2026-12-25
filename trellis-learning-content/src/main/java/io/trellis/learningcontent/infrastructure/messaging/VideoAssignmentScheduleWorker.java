package io.trellis.learningcontent.infrastructure.messaging;

import io.trellis.common.context.RequestContext;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.learningcontent.application.videolesson.usecase.scheduling.OpenDueVideoAssignmentsUseCase;
import io.trellis.platform.persistence.ConditionalOnServingApp;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Announces video assignments at their opening time, on one instance at a time. */
@Component
@ConditionalOnProperty(
    prefix = "trellis.video.assignments",
    name = "worker-enabled",
    havingValue = "true",
    matchIfMissing = true)
@ConditionalOnServingApp
@RequiredArgsConstructor
public class VideoAssignmentScheduleWorker {
  private static final String COMPONENT = "video-assignment-schedule";

  private final OpenDueVideoAssignmentsUseCase openDue;
  private final Clock clock;

  @Scheduled(fixedDelayString = "${trellis.video.assignments.interval:PT30S}")
  public void tick() {
    try {
      boolean more;
      do {
        more = openDue.execute(RequestContext.system(COMPONENT, clock));
      } while (more);
    } catch (TrellisException busy) {
      // Another instance holds the job; it works through the same rows.
      if (busy.errorCode() != PlatformErrorCode.LOCK_NOT_ACQUIRED) {
        throw busy;
      }
    }
  }
}

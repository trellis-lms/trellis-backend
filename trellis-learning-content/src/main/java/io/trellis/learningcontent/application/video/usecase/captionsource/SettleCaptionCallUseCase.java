package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.dto.CaptionCallOutcome;
import io.trellis.learningcontent.api.dto.CaptionReservationState;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.PublicVideoPermissions;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.port.CaptionReservationRecord;
import io.trellis.learningcontent.application.video.port.CaptionUsageRepository;
import io.trellis.learningcontent.application.video.support.CaptionCallAccess;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Records how a reserved call ended and what it really cost; a second report changes nothing. */
@Service
@RequiredArgsConstructor
public class SettleCaptionCallUseCase {
  private static final String CALL_TIMER = "video.caption.source.call";
  private static final String COST_COUNTER = "video.caption.source.cost";
  private static final String SOURCE_TAG = "source";
  private static final String OUTCOME_TAG = "outcome";

  private final CaptionUsageRepository usage;
  private final CaptionCallAccess access;
  private final ValidationPipeline<SettleCaptionCallCommand> validationPipeline;
  private final MeterRegistry meters;

  @SecurityAudited(value = SecurityAction.WORKER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = {VideoPermissions.RECORD, PublicVideoPermissions.CLASSIFY})
  @Transactional
  @Observed(name = "video.caption.source.settle")
  public void execute(final RequestContext ctx, final SettleCaptionCallCommand command) {
    validationPipeline.validate(ctx, command);

    final CaptionReservationRecord reservation =
        usage.lock(command.key()).orElseThrow(() -> VideoErrors.reservationNotFound(command.key()));
    access.require(ctx, reservation.source());
    if (reservation.state() == CaptionReservationState.SETTLED) {
      return;
    }

    usage.settle(command.key(), command.outcome(), command.costMicros(), command.durationMs());
    // The difference goes to the day the call was reserved on, even when it ends after midnight.
    usage.correct(
        reservation.source(),
        reservation.day(),
        command.costMicros() - reservation.costMicros(),
        command.outcome() == CaptionCallOutcome.SUCCEEDED);

    meters
        .timer(
            CALL_TIMER,
            SOURCE_TAG,
            reservation.source().name(),
            OUTCOME_TAG,
            command.outcome().name())
        .record(Duration.ofMillis(command.durationMs()));
    meters
        .counter(COST_COUNTER, SOURCE_TAG, reservation.source().name())
        .increment(command.costMicros());
  }
}

package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.dto.CaptionReservationRefusal;
import io.trellis.learningcontent.api.dto.CaptionReservationState;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.PublicVideoPermissions;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.port.CaptionReservationRecord;
import io.trellis.learningcontent.application.video.port.CaptionSourceRepository;
import io.trellis.learningcontent.application.video.port.CaptionUsageRecord;
import io.trellis.learningcontent.application.video.port.CaptionUsageRepository;
import io.trellis.learningcontent.application.video.support.CaptionCallAccess;
import io.trellis.learningcontent.application.video.view.CaptionReservationView;
import io.trellis.learningcontent.application.video.view.CaptionSourceView;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Takes one call and its cost out of today's caps before the worker makes it. */
@Service
@RequiredArgsConstructor
public class ReserveCaptionCallUseCase {
  private final CaptionUsageRepository usage;
  private final CaptionCallAccess access;
  private final CaptionSourceRepository sources;
  private final ValidationPipeline<ReserveCaptionCallCommand> validationPipeline;

  @SecurityAudited(value = SecurityAction.WORKER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = {VideoPermissions.RECORD, PublicVideoPermissions.CLASSIFY})
  @Transactional
  @Observed(name = "video.caption.source.reserve")
  public CaptionReservationView execute(
      final RequestContext ctx, final ReserveCaptionCallCommand command) {
    access.require(ctx, command.source());
    validationPipeline.validate(ctx, command);

    final Instant now = ctx.requestTime();
    final LocalDate today = LocalDate.ofInstant(now, ZoneOffset.UTC);
    final CaptionReservationRecord reservation =
        new CaptionReservationRecord(
            command.key(),
            command.source(),
            today,
            CaptionReservationState.RESERVED,
            command.costMicros(),
            now);
    if (!usage.insert(reservation)) {
      return repeated(command);
    }

    if (usage.charge(command.source(), today, command.costMicros())) {
      return new CaptionReservationView(true, null);
    }
    usage.delete(command.key());
    return new CaptionReservationView(false, refusalOf(command, today));
  }

  /**
   * Only the very same call, still open, gets its first answer again. Anything else would be a
   * second call riding on a charge that was made once.
   */
  private CaptionReservationView repeated(final ReserveCaptionCallCommand command) {
    final CaptionReservationRecord first = usage.lock(command.key()).orElseThrow();
    if (first.source() != command.source()
        || first.costMicros() != command.costMicros()
        || first.state() != CaptionReservationState.RESERVED) {
      throw VideoErrors.reservationKeyReused(command.key());
    }
    return new CaptionReservationView(true, null);
  }

  private CaptionReservationRefusal refusalOf(
      final ReserveCaptionCallCommand command, final LocalDate today) {
    final CaptionSourceView source =
        sources.sources().stream()
            .filter(view -> view.source() == command.source())
            .findFirst()
            .orElseThrow();
    if (!source.enabled()) {
      return CaptionReservationRefusal.DISABLED;
    }
    final int calls =
        usage.between(today, today).stream()
            .filter(record -> record.source() == command.source())
            .mapToInt(CaptionUsageRecord::calls)
            .sum();
    return source.dailyCallCap() != null && calls >= source.dailyCallCap()
        ? CaptionReservationRefusal.CALL_CAP
        : CaptionReservationRefusal.COST_CAP;
  }
}

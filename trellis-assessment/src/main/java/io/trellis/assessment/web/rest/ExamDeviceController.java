package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.assessment.application.attempt.usecase.DeviceMonitorQuery;
import io.trellis.assessment.application.attempt.usecase.ListDeviceEventsUseCase;
import io.trellis.assessment.application.attempt.usecase.ListExamLocksUseCase;
import io.trellis.assessment.application.attempt.view.DeviceEventView;
import io.trellis.assessment.application.attempt.view.ExamLockView;
import io.trellis.assessment.domain.attempt.model.DeviceEventKind;
import io.trellis.assessment.web.rest.dto.devices.DeviceEventPage;
import io.trellis.assessment.web.rest.dto.devices.ExamLockPage;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** REST for watching exam device locks and conflicts. Recovery is on the paper itself. */
@FeatureSwitched(AssessmentFeatureFlags.EXAMS)
@RestController
@RequestMapping("/api/exam-devices")
@RequiredArgsConstructor
class ExamDeviceController {

  private final ListDeviceEventsUseCase listEvents;
  private final ListExamLocksUseCase listLocks;

  @GetMapping("/events")
  public DeviceEventPage listExamDeviceEvents(
      final RequestContext ctx,
      @RequestParam(required = false) final String roundId,
      @RequestParam(required = false) final String round,
      @RequestParam(required = false) final String person,
      @RequestParam(required = false) final DeviceEventKind kind,
      @RequestParam(required = false) final Instant from,
      @RequestParam(required = false) final Instant to,
      @RequestParam(defaultValue = "" + ListDeviceEventsUseCase.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    final CursorPage<DeviceEventView> page =
        listEvents.execute(
            ctx, new DeviceMonitorQuery(roundId, round, person, kind, from, to), first, after);
    return new DeviceEventPage(page.items(), page.nextCursor(), page.hasNext());
  }

  @GetMapping("/locks")
  public ExamLockPage listExamDeviceLocks(
      final RequestContext ctx,
      @RequestParam(required = false) final String roundId,
      @RequestParam(required = false) final String round,
      @RequestParam(required = false) final String person,
      @RequestParam(defaultValue = "" + ListDeviceEventsUseCase.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    final CursorPage<ExamLockView> page =
        listLocks.execute(
            ctx, new DeviceMonitorQuery(roundId, round, person, null, null, null), first, after);
    return new ExamLockPage(page.items(), page.nextCursor(), page.hasNext());
  }
}

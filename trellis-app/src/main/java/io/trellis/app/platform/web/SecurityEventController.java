package io.trellis.app.platform.web;

import io.swagger.v3.oas.annotations.Operation;
import io.trellis.app.platform.application.usecase.security.SearchSecurityEventsUseCase;
import io.trellis.app.platform.dto.security.SecurityEventPage;
import io.trellis.app.platform.mapper.SecurityEventMapper;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.PageSize;
import io.trellis.common.security.SecurityAction;
import io.trellis.platform.security.audit.SecurityEventFilter;
import io.trellis.platform.security.audit.SecurityEventRecorder.Outcome;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Operator search over security outcomes (sign-ins, refusals, errors). */
@RestController
@RequestMapping("/api/platform/security-events")
@RequiredArgsConstructor
public class SecurityEventController {
  private final SearchSecurityEventsUseCase searchSecurityEvents;

  @Operation(operationId = "searchSecurityEvents")
  @GetMapping
  public SecurityEventPage search(
      final RequestContext ctx,
      @RequestParam(defaultValue = PageSize.DEFAULT_TEXT) final int first,
      @RequestParam(required = false) final String after,
      @RequestParam(required = false) final String actorId,
      @RequestParam(required = false) final SecurityAction action,
      @RequestParam(required = false) final Outcome outcome,
      @RequestParam(required = false) final String errorCode,
      @RequestParam(required = false) final String correlationId,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          final Instant occurredFrom,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          final Instant occurredTo) {
    return SecurityEventMapper.toSecurityEventPage(
        searchSecurityEvents.execute(
            ctx,
            new SecurityEventFilter(
                actorId,
                action == null ? null : action.name(),
                outcome == null ? null : outcome.name(),
                errorCode,
                correlationId,
                occurredFrom,
                occurredTo),
            after,
            first));
  }
}

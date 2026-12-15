package io.trellis.app.platform.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.trellis.app.config.AuditRateLimitConfiguration;
import io.trellis.app.platform.application.usecase.audit.ExportAuditEventsUseCase;
import io.trellis.app.platform.application.usecase.audit.SearchAuditEventsUseCase;
import io.trellis.app.platform.dto.audit.AuditEventPage;
import io.trellis.app.platform.mapper.AuditCsvWriter;
import io.trellis.app.platform.mapper.AuditEventMapper;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.PageSize;
import io.trellis.platform.audit.AuditEventFilter;
import io.trellis.platform.audit.AuditEventRecord;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/** Operator search over the audit trail. */
@RestController
@RequestMapping("/api/platform/audit-events")
@RequiredArgsConstructor
public class AuditEventController {
  private final SearchAuditEventsUseCase searchAuditEvents;
  private final ExportAuditEventsUseCase exportAuditEvents;

  @Operation(operationId = "search")
  @GetMapping
  public AuditEventPage search(
      final RequestContext ctx,
      @RequestParam(defaultValue = PageSize.DEFAULT_TEXT) final int first,
      @RequestParam(required = false) final String after,
      @RequestParam(required = false) final String aggregateType,
      @RequestParam(required = false) final String aggregateId,
      @RequestParam(required = false) final String actorId,
      @RequestParam(required = false) final String action,
      @RequestParam(required = false) final String correlationId,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          final Instant occurredFrom,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          final Instant occurredTo) {
    return AuditEventMapper.toAuditEventPage(
        searchAuditEvents.execute(
            ctx,
            new AuditEventFilter(
                aggregateType,
                aggregateId,
                actorId,
                action,
                correlationId,
                occurredFrom,
                occurredTo),
            after,
            first));
  }

  @ApiResponse(
      responseCode = "200",
      content = @Content(mediaType = "text/csv", schema = @Schema(type = "string")))
  @GetMapping("/export")
  @RateLimited(policy = AuditRateLimitConfiguration.EXPORT_POLICY)
  public ResponseEntity<StreamingResponseBody> export(
      final RequestContext ctx,
      @RequestParam(required = false) final String aggregateType,
      @RequestParam(required = false) final String aggregateId,
      @RequestParam(required = false) final String actorId,
      @RequestParam(required = false) final String action,
      @RequestParam(required = false) final String correlationId,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          final Instant occurredFrom,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          final Instant occurredTo) {
    final List<AuditEventRecord> rows =
        exportAuditEvents.execute(
            ctx,
            new AuditEventFilter(
                aggregateType,
                aggregateId,
                actorId,
                action,
                correlationId,
                occurredFrom,
                occurredTo));

    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_TYPE, AuditCsvWriter.CONTENT_TYPE)
        .header(HttpHeaders.CONTENT_DISPOSITION, AuditCsvWriter.DOWNLOAD)
        .header(HttpHeaders.CACHE_CONTROL, AuditCsvWriter.CACHE_CONTROL)
        .body(output -> AuditCsvWriter.write(output, rows));
  }
}

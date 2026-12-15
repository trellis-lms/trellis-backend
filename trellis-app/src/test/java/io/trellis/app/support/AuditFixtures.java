package io.trellis.app.support;

import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.aspect.audit.AuditRecorder;
import io.trellis.platform.security.audit.SecurityEventRecorder;
import java.time.Instant;
import java.util.Set;
import lombok.Builder;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Writes audit and security rows with chosen values. The production recorders are the only writers,
 * so the fixtures go through them: a test sees what a real request would have stored.
 */
@RequiredArgsConstructor
public class AuditFixtures {
  private final AuditRecorder auditRecorder;
  private final SecurityEventRecorder securityRecorder;
  private final IdentityFixtures transactions;
  private final JdbcClient jdbc;

  @Builder
  public record AuditRow(
      Instant occurredAt,
      String actorId,
      String action,
      String aggregateType,
      String aggregateId,
      String correlationId) {}

  public void audit(final AuditRow row) {
    val context =
        RequestContext.builder()
            .actor(Actor.user(row.actorId(), Set.of(), Set.of()))
            .correlationId(row.correlationId())
            .requestTime(row.occurredAt())
            .build();
    transactions
        .tx()
        .executeWithoutResult(
            status ->
                auditRecorder.record(
                    new AuditEntry(
                        row.occurredAt(),
                        context,
                        row.action(),
                        row.aggregateType(),
                        row.aggregateId())));
  }

  // No bulk recorder API exists; seed the export-cap boundary without 10,001 separate transactions.
  public void auditRows(final String aggregateType, final int count) {
    jdbc.sql(
            """
        INSERT INTO audit_event(occurred_at,actor_type,actor_id,action,aggregate_type,aggregate_id,correlation_id)
        SELECT TIMESTAMPTZ '2001-01-01 00:00:00+00', 'USER', 'fixture-actor', 'fixture.created',
               :aggregateType, item::text, 'fixture-correlation'
          FROM generate_series(1, :count) AS item
        """)
        .param("aggregateType", aggregateType)
        .param("count", count)
        .update();
  }

  public void security(
      final String actorId,
      final String correlationId,
      final SecurityAction action,
      final SecurityEventRecorder.Outcome outcome,
      final String errorCode) {
    val context =
        RequestContext.builder()
            .actor(Actor.user(actorId, Set.of(), Set.of()))
            .correlationId(correlationId)
            .requestTime(Instant.now())
            .build();
    securityRecorder.record(context, action, outcome, errorCode);
  }
}

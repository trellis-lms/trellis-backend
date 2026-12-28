package io.trellis.platform.security.audit;

import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.platform.security.audit.persistence.SecurityEventEntity;
import io.trellis.platform.security.audit.persistence.SecurityEventRepository;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** Fixed allowlist schema. Failure records survive the rejected business transaction. */
public final class SecurityEventRecorder {
  public enum Outcome {
    SUCCESS,
    REJECTED,
    ERROR
  }

  private static final Logger log = LoggerFactory.getLogger(SecurityEventRecorder.class);
  private final SecurityEventRepository events;
  private final TransactionTemplate transaction;
  private final Clock clock;
  private final MeterRegistry meters;

  public SecurityEventRecorder(
      SecurityEventRepository events,
      PlatformTransactionManager manager,
      Clock clock,
      MeterRegistry meters) {
    this.events = events;
    this.clock = clock;
    this.meters = meters;
    transaction = new TransactionTemplate(manager);
    transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    transaction.setTimeout(2);
  }

  public void record(RequestContext ctx, SecurityAction action, Outcome outcome, String errorCode) {
    try {
      transaction.executeWithoutResult(
          status ->
              events.append(
                  new SecurityEventEntity(
                      clock.instant(),
                      ctx.actor().type().name(),
                      ctx.actor().id(),
                      action.name(),
                      outcome.name(),
                      errorCode,
                      ctx.correlationId())));
    } catch (RuntimeException unavailable) {
      meters.counter("trellis.security.audit", "outcome", "unavailable").increment();
      log.atWarn()
          .addKeyValue("action", action.name())
          .addKeyValue("outcome", outcome.name())
          .addKeyValue("correlation_id", ctx.correlationId())
          .log("Security event persistence unavailable");
    }
  }
}

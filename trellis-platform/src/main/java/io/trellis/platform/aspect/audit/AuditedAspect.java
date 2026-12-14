package io.trellis.platform.aspect.audit;

import io.trellis.common.aop.Audited;
import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import io.trellis.platform.aspect.AspectOrder;
import io.trellis.platform.aspect.support.AspectContexts;
import io.trellis.platform.aspect.support.SpelKeyEvaluator;
import io.trellis.platform.error.PlatformMessages;
import java.time.Clock;
import java.util.Map;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Enforces {@link Audited}; ordered inside the transaction (see {@code AspectOrder}). */
@Aspect
@Order(AspectOrder.AUDITED)
public class AuditedAspect {
  private final AuditRecorder recorder;
  private final SpelKeyEvaluator spel;
  private final Clock clock;

  public AuditedAspect(AuditRecorder recorder, SpelKeyEvaluator spel, Clock clock) {
    this.recorder = recorder;
    this.spel = spel;
    this.clock = clock;
  }

  @Around("@annotation(audited)")
  public Object audit(ProceedingJoinPoint pjp, Audited audited) throws Throwable {
    if (!TransactionSynchronizationManager.isActualTransactionActive()) {
      throw new IllegalTransactionStateException(
          PlatformMessages.AUDITED_WITHOUT_TRANSACTION.formatted(
              AspectContexts.operationName(pjp)));
    }
    Object result = pjp.proceed();
    Map<String, Object> resultVariables =
        result == null ? Map.of() : Map.of(SpelKeyEvaluator.RESULT_VARIABLE, result);
    RequestContext ctx = AspectContexts.requestContext(pjp, clock);
    if (!audited.actor().isEmpty()) {
      Actor actor =
          spel.evaluate(
              audited.actor(),
              AspectContexts.method(pjp),
              pjp.getArgs(),
              resultVariables,
              Actor.class);
      ctx = actor == null ? ctx : ctx.withActor(actor);
    }
    String aggregateId =
        audited.aggregateId().isEmpty()
            ? null
            : spel.evaluate(
                audited.aggregateId(), AspectContexts.method(pjp), pjp.getArgs(), resultVariables);
    recorder.record(
        new AuditEntry(
            clock.instant(), ctx, audited.action(), audited.aggregateType(), aggregateId));
    return result;
  }
}

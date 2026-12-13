package io.trellis.platform.aspect.audit;

import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.TrellisException;
import io.trellis.common.security.AttributedRejection;
import io.trellis.common.security.SecurityAction;
import io.trellis.platform.aspect.AspectOrder;
import io.trellis.platform.aspect.support.AspectContexts;
import io.trellis.platform.aspect.support.SpelKeyEvaluator;
import io.trellis.platform.security.audit.SecurityEventRecorder;
import java.time.Clock;
import java.util.Map;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;

/**
 * Enforces {@link SecurityAudited}. Ordered outside the transaction, so the security event is
 * written after the business transaction has released its connection: recording inside it would
 * hold one pooled connection while {@link SecurityEventRecorder} borrows a second.
 */
@Aspect
@Order(AspectOrder.REQUIRES_PERMISSION - 1)
public class SecurityOutcomeAspect {
  private final SecurityEventRecorder events;
  private final SpelKeyEvaluator spel;
  private final Clock clock;

  public SecurityOutcomeAspect(
      final SecurityEventRecorder events, final SpelKeyEvaluator spel, final Clock clock) {
    this.events = events;
    this.spel = spel;
    this.clock = clock;
  }

  @Around("@annotation(audited)")
  public Object observe(final ProceedingJoinPoint pjp, final SecurityAudited audited)
      throws Throwable {
    final RequestContext ctx = AspectContexts.requestContext(pjp, clock);
    try {
      final Object result = pjp.proceed();
      if (audited.recordSuccess()) {
        events.record(
            successContext(pjp, audited, ctx, result),
            audited.value(),
            SecurityEventRecorder.Outcome.SUCCESS,
            null);
      }
      return result;
    } catch (final TrellisException rejected) {
      recordRejection(ctx, audited.value(), rejected);
      throw rejected;
    } catch (final Throwable error) {
      events.record(ctx, audited.value(), SecurityEventRecorder.Outcome.ERROR, null);
      throw error;
    }
  }

  private RequestContext successContext(
      final ProceedingJoinPoint pjp,
      final SecurityAudited audited,
      final RequestContext ctx,
      final Object result) {
    if (audited.actor().isEmpty()) {
      return ctx;
    }
    final Actor actor =
        spel.evaluate(
            audited.actor(),
            AspectContexts.method(pjp),
            pjp.getArgs(),
            result == null ? Map.of() : Map.of(SpelKeyEvaluator.RESULT_VARIABLE, result),
            Actor.class);
    return actor == null ? ctx : ctx.withActor(actor);
  }

  private void recordRejection(
      final RequestContext ctx, final SecurityAction annotated, final TrellisException rejected) {
    RequestContext recordedCtx = ctx;
    SecurityAction action = annotated;
    if (rejected instanceof AttributedRejection attributed) {
      recordedCtx = ctx.withActor(attributed.attributedActor());
      action = attributed.attributedAction().orElse(annotated);
    }
    events.record(
        recordedCtx,
        action,
        rejected.errorCode().category().isServerError()
            ? SecurityEventRecorder.Outcome.ERROR
            : SecurityEventRecorder.Outcome.REJECTED,
        rejected.errorCode().code());
  }
}

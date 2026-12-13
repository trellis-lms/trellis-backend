package io.trellis.common.aop;

import io.trellis.common.security.SecurityAction;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Records a {@code security_event} row for every outcome of the method: success, rejection (a
 * {@code TrellisException}, with its error code) or unexpected error. The row is written after the
 * method's transaction has completed, in its own short transaction, so recording never needs a
 * second connection while the business transaction holds one.
 *
 * <p>A rejection implementing {@link io.trellis.common.security.AttributedRejection} is recorded
 * under the account and action it names instead of the caller and {@link #value()}.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface SecurityAudited {
  SecurityAction value();

  boolean recordSuccess() default true;

  /**
   * SpEL over the parameters and {@code #result} yielding the {@code Actor} recorded on success,
   * e.g. {@code #result.actor()} when the caller is anonymous until the method resolves the
   * account. Empty means the actor of the method's {@code RequestContext}.
   */
  String actor() default "";
}

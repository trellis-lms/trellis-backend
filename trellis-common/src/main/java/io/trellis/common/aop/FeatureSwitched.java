package io.trellis.common.aop;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Puts a web handler, or every handler of a controller, behind server-side feature switches. While
 * any named switch is off the endpoint answers 404 {@code FEATURE_DISABLED} to everyone, before the
 * request is read, rate limited per policy, or authorized. A method adds to its controller's
 * switches.
 *
 * <p><b>Use</b> for a whole product area that a deployment may switch off. To release one
 * operation, or to leave one module's part out of a cross-feature read, use
 * {@code @RequiresFeature}.
 *
 * <p>Only web requests pass through it: event consumers and scheduled work keep running.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface FeatureSwitched {
  /** Flag names as declared in {@code FeatureFlags}; all of them must be on. */
  String[] value();
}

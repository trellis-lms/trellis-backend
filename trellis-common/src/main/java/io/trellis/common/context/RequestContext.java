package io.trellis.common.context;

import io.trellis.common.error.CommonMessages;
import io.trellis.common.id.UuidV7;
import io.trellis.common.preview.PreviewLens;
import io.trellis.common.validation.Checks;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

/**
 * Immutable context of one operation: actor, correlation id, trace id, locale, tenant and the time
 * the operation started. Changes are copy-on-write via the {@code withX} methods.
 *
 * <p>Pass it explicitly as the first parameter of application-service methods: {@code
 * notifications.publish(ctx, command)}. Tests build one in a line with {@link #builder()} or {@link
 * #system}.
 *
 * @param actor who acts; never null (use {@link Actor#anonymous()})
 * @param correlationId request or job correlation id; never blank
 * @param traceId OpenTelemetry trace id, or null when tracing is off
 * @param locale preferred locale for messages
 * @param tenantId placeholder for multi-tenancy; null in single-tenant deployments
 * @param requestTime when the operation started; business code uses this instead of reading the
 *     clock again
 * @param previewLens the audience preview this request is made under, or null; read it through
 *     {@link #preview()}
 */
public record RequestContext(
    Actor actor,
    String correlationId,
    String traceId,
    Locale locale,
    String tenantId,
    Instant requestTime,
    PreviewLens previewLens) {

  public RequestContext {
    Checks.notNull(actor, CommonMessages.Fields.ACTOR);
    Checks.notBlank(correlationId, CommonMessages.Fields.CORRELATION_ID);
    Checks.notNull(locale, CommonMessages.Fields.LOCALE);
    Checks.notNull(requestTime, CommonMessages.Fields.REQUEST_TIME);
  }

  /** Context for work the application starts itself (scheduler, relay, migration). */
  public static RequestContext system(String component, Clock clock) {
    return builder()
        .actor(Actor.system(component))
        .correlationId(UuidV7.next(clock).toString())
        .requestTime(clock.instant())
        .build();
  }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return new Builder()
        .actor(actor)
        .correlationId(correlationId)
        .traceId(traceId)
        .locale(locale)
        .tenantId(tenantId)
        .requestTime(requestTime)
        .previewLens(previewLens);
  }

  /** The audience preview this request runs under; empty for every ordinary request. */
  public Optional<PreviewLens> preview() {
    return Optional.ofNullable(previewLens);
  }

  public Optional<String> findTraceId() {
    return Optional.ofNullable(traceId);
  }

  public Optional<String> findTenantId() {
    return Optional.ofNullable(tenantId);
  }

  public RequestContext withActor(Actor newActor) {
    return toBuilder().actor(newActor).build();
  }

  public RequestContext withCorrelationId(String newCorrelationId) {
    return toBuilder().correlationId(newCorrelationId).build();
  }

  public RequestContext withTraceId(String newTraceId) {
    return toBuilder().traceId(newTraceId).build();
  }

  public RequestContext withLocale(Locale newLocale) {
    return toBuilder().locale(newLocale).build();
  }

  public RequestContext withTenantId(String newTenantId) {
    return toBuilder().tenantId(newTenantId).build();
  }

  public RequestContext withPreview(PreviewLens newLens) {
    return toBuilder().previewLens(newLens).build();
  }

  /** Mutable builder; {@link #build()} validates. */
  public static final class Builder {
    private Actor actor = Actor.anonymous();
    private String correlationId;
    private String traceId;
    private Locale locale = Locale.ENGLISH;
    private String tenantId;
    private Instant requestTime;
    private PreviewLens previewLens;

    private Builder() {}

    public Builder actor(Actor value) {
      this.actor = value;
      return this;
    }

    public Builder correlationId(String value) {
      this.correlationId = value;
      return this;
    }

    public Builder traceId(String value) {
      this.traceId = value;
      return this;
    }

    public Builder locale(Locale value) {
      this.locale = value;
      return this;
    }

    public Builder tenantId(String value) {
      this.tenantId = value;
      return this;
    }

    public Builder requestTime(Instant value) {
      this.requestTime = value;
      return this;
    }

    public Builder previewLens(PreviewLens value) {
      this.previewLens = value;
      return this;
    }

    public RequestContext build() {
      return new RequestContext(
          actor, correlationId, traceId, locale, tenantId, requestTime, previewLens);
    }
  }
}

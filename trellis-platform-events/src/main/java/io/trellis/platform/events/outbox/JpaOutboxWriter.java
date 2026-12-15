package io.trellis.platform.events.outbox;

import io.trellis.common.context.Actor;
import io.trellis.common.context.ActorType;
import io.trellis.common.context.RequestContext;
import io.trellis.common.context.TraceContextAccessor;
import io.trellis.common.id.UuidV7;
import io.trellis.common.preview.PreviewGuards;
import io.trellis.platform.events.EventsProperties;
import io.trellis.platform.events.error.EventsMessages;
import io.trellis.platform.events.persistence.*;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Inserts into {@code outbox_event}. See {@link OutboxWriter} for the transaction rule. */
public class JpaOutboxWriter implements OutboxWriter {
  static final String HEADER_CORRELATION_ID = "correlationId";
  static final String HEADER_TRACEPARENT = "traceparent";
  static final String HEADER_ACTOR_TYPE = "actorType";
  static final String HEADER_ACTOR_ID = "actorId";

  private final OutboxEventRepository events;
  private final JsonMapper json;
  private final TopicResolver topics;
  private final TraceContextAccessor trace;
  private final EventsProperties properties;
  private final Clock clock;

  public JpaOutboxWriter(
      OutboxEventRepository events,
      JsonMapper json,
      TopicResolver topics,
      TraceContextAccessor trace,
      EventsProperties properties,
      Clock clock) {
    this.events = events;
    this.json = json;
    this.topics = topics;
    this.trace = trace;
    this.properties = properties;
    this.clock = clock;
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public UUID append(RequestContext ctx, OutboxMessage message) {
    PreviewGuards.forbidSideEffects(ctx);
    UUID eventId = UuidV7.next(clock);
    events.save(
        new OutboxEventEntity(
            eventId,
            message.eventType(),
            message.eventVersion(),
            message.aggregateType(),
            message.aggregateId(),
            message.partitionKey(),
            Shards.of(message.partitionKey(), properties.relay().shards()),
            topics.topicFor(message.eventType()),
            write(message.payload()),
            write(headers(ctx)),
            clock.instant()));
    return eventId;
  }

  private Map<String, String> headers(RequestContext ctx) {
    Map<String, String> headers = new LinkedHashMap<>();
    headers.put(HEADER_CORRELATION_ID, ctx.correlationId());
    trace.traceparent().ifPresent(tp -> headers.put(HEADER_TRACEPARENT, tp));
    Actor actor = ctx.actor();
    if (actor.type() != ActorType.ANONYMOUS) {
      headers.put(HEADER_ACTOR_TYPE, actor.type().name());
      headers.put(HEADER_ACTOR_ID, actor.id());
    }
    return headers;
  }

  private String write(Object value) {
    try {
      return json.writeValueAsString(value);
    } catch (JacksonException e) {
      throw new IllegalArgumentException(
          EventsMessages.OUTBOX_VALUE_NOT_SERIALISABLE.formatted(value.getClass().getSimpleName()),
          e);
    }
  }
}

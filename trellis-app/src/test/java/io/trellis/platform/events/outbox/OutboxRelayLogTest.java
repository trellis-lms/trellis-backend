package io.trellis.platform.events.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.trellis.common.logging.LogKeys;
import io.trellis.platform.events.EventsProperties;
import io.trellis.platform.events.persistence.OutboxEventEntity;
import io.trellis.platform.events.persistence.OutboxEventRepository;
import io.trellis.platform.events.transport.EventTransport;
import io.trellis.platform.events.transport.SendOutcome;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** The relay has no request behind it, so what it logs about a row must carry the row's id. */
class OutboxRelayLogTest {
  @Test
  void aRejectedRowIsLoggedUnderTheCorrelationIdThatWroteIt() {
    val events = mock(OutboxEventRepository.class);
    val transport = mock(EventTransport.class);
    val row = mock(OutboxEventEntity.class);
    when(row.getEventId()).thenReturn(UUID.randomUUID());
    when(row.getEventType()).thenReturn("sample.changed");
    when(row.getEventVersion()).thenReturn((short) 1);
    when(row.getAggregateId()).thenReturn("1");
    when(row.getPartitionKey()).thenReturn("1");
    when(row.getTopic()).thenReturn("sample.changed");
    when(row.getPayload()).thenReturn("{}");
    when(row.getHeaders()).thenReturn("{\"correlationId\":\"request-0001\"}");
    when(row.getCreatedAt()).thenReturn(Instant.EPOCH);
    when(events.lockShard(anyLong())).thenReturn(true);
    when(events.dueHeads(anyInt(), any(), anyInt())).thenReturn(List.of(row));
    when(transport.name()).thenReturn("test");
    when(transport.send(any(), any()))
        .thenReturn(List.of(new SendOutcome.RowRejected("too large")));
    val second = Duration.ofSeconds(1);
    val relay =
        new OutboxRelay(
            events,
            mock(TransactionTemplate.class),
            transport,
            new EnvelopeCodec(JsonMapper.builder().build(), "test"),
            new EventsProperties.Relay(true, 1, 1, second, 1, 3, second, second, second, second),
            new SimpleMeterRegistry(),
            Clock.systemUTC());
    val logger = (Logger) LoggerFactory.getLogger(OutboxRelay.class);
    val appender = new ListAppender<ILoggingEvent>();
    appender.start();
    logger.addAppender(appender);
    try {
      relay.onePass(0);
    } finally {
      logger.detachAppender(appender);
    }

    assertThat(appender.list)
        .singleElement()
        .satisfies(
            line ->
                assertThat(line.getMDCPropertyMap())
                    .containsEntry(LogKeys.CORRELATION_ID, "request-0001"));
    assertThat(MDC.get(LogKeys.CORRELATION_ID)).isNull();
  }
}

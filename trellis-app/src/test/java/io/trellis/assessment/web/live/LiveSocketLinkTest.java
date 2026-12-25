package io.trellis.assessment.web.live;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.trellis.assessment.api.dto.LiveRole;
import io.trellis.assessment.api.live.LiveProtocol;
import io.trellis.assessment.api.live.LiveServerMessageType;
import io.trellis.assessment.application.livechallenge.support.LiveMetrics;
import java.time.Clock;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

class LiveSocketLinkTest {
  @Test
  @Timeout(10)
  void aClientThatStopsReadingIsClosedAndNeverHoldsUpTheSender() throws Exception {
    // Given a session whose send never returns
    val stuck = new CountDownLatch(1);
    val session = mock(WebSocketSession.class);
    when(session.isOpen()).thenReturn(true);
    doAnswer(
            call -> {
              stuck.await();
              return null;
            })
        .when(session)
        .sendMessage(any());
    val gone = new CountDownLatch(1);
    try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
      val link =
          new LiveSocketLink(
              session,
              1L,
              LiveRole.PLAYER,
              1_024,
              Clock.systemUTC(),
              new LiveMetrics(new SimpleMeterRegistry()),
              executor,
              left -> gone.countDown());
      link.start();

      // When more than the buffer waits
      for (int message = 0; message < 10; message++) {
        link.send(LiveServerMessageType.LOBBY_CHANGED, "x".repeat(512));
      }

      // Then
      gone.await(5, TimeUnit.SECONDS);
      assertFalse(link.isOpen());
      verify(session, timeout(5_000).atLeastOnce()).close(new CloseStatus(LiveProtocol.CLOSE_LOST));
      stuck.countDown();
    }
  }
}

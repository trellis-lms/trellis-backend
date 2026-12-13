package io.trellis.identity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;

/** Expired live-session purge settings; the schedule itself is read by the worker (ADR 0009). */
@Getter
@Accessors(fluent = true)
@NoArgsConstructor
@AllArgsConstructor
public final class SessionPurgeProperties {

  @Value("${trellis.identity.session-purge.batch-size:500}")
  private int batchSize;
}

package io.trellis.identity;

import java.time.Duration;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;

/** Ended and expired preview purge settings; the schedule itself is read by the worker. */
@Getter
@Accessors(fluent = true)
@NoArgsConstructor
@AllArgsConstructor
public final class PreviewPurgeProperties {

  @Value("${trellis.preview.purge.batch-size:500}")
  private int batchSize;

  @Value("${trellis.preview.purge.retention:PT24H}")
  private Duration retention;
}

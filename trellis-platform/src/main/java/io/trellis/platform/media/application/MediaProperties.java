package io.trellis.platform.media.application;

import java.time.Duration;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.util.unit.DataSize;

/** Limits and timings of stored pictures; keys and comments in {@code config/media.yml}. */
@Getter
@Accessors(fluent = true)
public class MediaProperties {
  @Value("${trellis.media.max-size:5MB}")
  private DataSize maxSize;

  @Value("${trellis.media.upload-ttl:PT5M}")
  private Duration uploadTtl;

  @Value("${trellis.media.url-ttl:PT60S}")
  private Duration urlTtl;

  @Value("${trellis.media.purge.pending-after:PT1H}")
  private Duration pendingAfter;

  @Value("${trellis.media.purge.unused-after:PT24H}")
  private Duration unusedAfter;

  @Value("${trellis.media.purge.batch-size:100}")
  private int purgeBatchSize;
}

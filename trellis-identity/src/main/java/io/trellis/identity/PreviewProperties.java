package io.trellis.identity;

import java.time.Duration;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;

/** Audience preview lifetime and per-user limit. */
@Getter
@Accessors(fluent = true)
@NoArgsConstructor
@AllArgsConstructor
public final class PreviewProperties {

  @Value("${trellis.preview.ttl:PT2H}")
  private Duration ttl;

  @Value("${trellis.preview.max-active-per-user:3}")
  private int maxActivePerUser;
}

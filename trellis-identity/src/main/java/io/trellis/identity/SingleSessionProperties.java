package io.trellis.identity;

import java.time.Duration;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;

/** Single-active-session toggle and refresh rotation grace settings (ADR 0009). */
@Getter
@Accessors(fluent = true)
@NoArgsConstructor
@AllArgsConstructor
public final class SingleSessionProperties {

  @Value("${trellis.identity.single-session.enabled:false}")
  private boolean enabled;

  @Value("${trellis.identity.single-session.refresh-grace:PT30S}")
  private Duration refreshGrace;
}

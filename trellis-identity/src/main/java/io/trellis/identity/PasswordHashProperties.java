package io.trellis.identity;

import java.time.Duration;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;

/** Bounds on concurrent password hashing. */
@Getter
@Accessors(fluent = true)
@NoArgsConstructor
@AllArgsConstructor
public final class PasswordHashProperties {

  @Value("${trellis.identity.password-hash.max-concurrent:0}")
  private int maxConcurrent;

  @Value("${trellis.identity.password-hash.wait-timeout:PT5S}")
  private Duration waitTimeout;

  /** The same hint every shed request gets. */
  @Value("${trellis.web.concurrency.retry-after:PT1S}")
  private Duration retryAfter;
}

package io.trellis.app.security;

import io.trellis.common.time.MutableClock;
import java.time.Instant;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * A clock a test can move. Shared on purpose: every extra combination of test configuration is one
 * more application context cached in the test JVM's heap.
 */
@TestConfiguration(proxyBeanMethods = false)
public class MutableClockTestConfig {
  @Bean
  @Primary
  MutableClock mutableClock() {
    return new MutableClock(Instant.parse("2026-12-15T10:00:00Z"));
  }
}

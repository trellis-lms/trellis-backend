package io.trellis.app.security;

import io.trellis.common.time.MutableClock;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * The application clock of the shared integration-test context. It follows the system clock until a
 * test moves it, and {@code MutableClockResetListener} undoes the move before the next test.
 */
@TestConfiguration(proxyBeanMethods = false)
public class MutableClockTestConfig {
  @Bean
  @Primary
  MutableClock mutableClock() {
    return MutableClock.followingSystem();
  }
}

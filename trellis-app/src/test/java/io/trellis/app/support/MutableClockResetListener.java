package io.trellis.app.support;

import io.trellis.common.time.MutableClock;
import org.springframework.test.context.TestContext;
import org.springframework.test.context.TestExecutionListener;

/** Keeps one test's time travel out of the next test, which shares the same context and clock. */
public final class MutableClockResetListener implements TestExecutionListener {
  @Override
  public void beforeTestClass(final TestContext testContext) {
    reset(testContext);
  }

  @Override
  public void beforeTestMethod(final TestContext testContext) {
    reset(testContext);
  }

  private static void reset(final TestContext testContext) {
    testContext.getApplicationContext().getBean(MutableClock.class).followSystem();
  }
}

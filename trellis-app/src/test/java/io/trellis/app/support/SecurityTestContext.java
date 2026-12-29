package io.trellis.app.support;

import io.trellis.app.config.FeatureFlags;
import io.trellis.assessment.api.StudentResultHome;
import io.trellis.assessment.api.TeacherExamHome;
import io.trellis.identity.application.port.AuthProviderReadiness;
import io.trellis.identity.application.port.DevelopmentMailServer;
import io.trellis.identity.application.port.IdentityMailDelivery;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.platform.security.audit.SecurityEventRecorder;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * The one application context integration tests share. A test that declares configuration of its
 * own makes Spring build and cache another context; {@code TestContextGuardrailTest} rejects that.
 * Anything a test needs to replace belongs here.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "trellis.identity.bcrypt-strength=10",
      "trellis.identity.break-glass-emails=" + SecurityTestContext.RECOVERY_EMAIL,
      // Every test calls from one address, so the per-address baseline would throttle whichever
      // tests run last. BaselineQuotaTest covers the quota itself.
      "trellis.rate-limit.http.client=1000000/PT1M",
      // The test client counts as a proxy, so a test may call from an address of its own with
      // X-Forwarded-For and meet the real per-address limits.
      "trellis.rate-limit.http.trusted-proxies=127.0.0.1/32,::1/128",
      "trellis.security.internal-key=" + SecurityTestContext.INTERNAL_KEY
    })
@ActiveProfiles("test")
@Import(SecurityTestConfiguration.class)
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@TestExecutionListeners(
    listeners = MutableClockResetListener.class,
    mergeMode = TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS)
@MockitoBean(types = IdentityMailDelivery.class)
@MockitoSpyBean(
    types = {
      PasswordHasher.class,
      SecurityEventRecorder.class,
      FeatureFlags.class,
      TeacherExamHome.class,
      StudentResultHome.class,
      AuthProviderReadiness.class,
      DevelopmentMailServer.class
    })
public @interface SecurityTestContext {
  String INTERNAL_KEY = "shared-test-internal-key";
  String RECOVERY_EMAIL = "recovery@example.test";
}

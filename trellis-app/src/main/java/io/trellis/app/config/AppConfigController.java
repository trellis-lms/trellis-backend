package io.trellis.app.config;

import io.trellis.app.config.mapper.AppConfigMapper;
import io.trellis.identity.api.MailAvailability;
import io.trellis.identity.api.UsableSignInMethods;
import io.trellis.identity.api.dto.AuthMethods;
import io.trellis.learningcontent.api.dto.TranslationRouting;
import io.trellis.learningcontent.application.video.port.TranslationProviderRepository;
import io.trellis.platform.web.security.PublicEndpoint;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code GET /api/app-config}: the configuration the browser may see, including client-visible
 * feature flags, usable sign-in methods, whether account mail can be sent and where machine
 * translations may be made. Public and cacheable because the web app needs it before sign-in. Shape
 * matches {@code AppConfig} in {@code web/src/shared/lib/featureFlags.ts}.
 */
@RestController
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class AppConfigController {
  private static final Duration MAX_AGE = Duration.ofSeconds(60);

  private final FeatureFlags flags;
  private final UsableSignInMethods signInMethods;
  private final MailAvailability mail;
  private final TranslationProviderRepository translationPolicy;

  @PublicEndpoint
  @GetMapping("/api/app-config")
  ResponseEntity<AppConfig> appConfig() {
    return ResponseEntity.ok()
        .cacheControl(CacheControl.maxAge(MAX_AGE).cachePublic())
        .body(
            AppConfigMapper.toAppConfig(
                flags.clientFlags(),
                signInMethods.usableMethods(),
                mail.isMailAvailable(),
                translationPolicy.routing()));
  }

  public record AppConfig(
      @NotNull ClientFeatureFlags featureFlags,
      @NotNull AuthMethods authMethods,
      @NotNull boolean mailAvailable,
      @NotNull TranslationRouting translation) {}
}

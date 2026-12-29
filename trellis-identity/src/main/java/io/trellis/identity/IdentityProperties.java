package io.trellis.identity;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;

/** Native user, session and user-action settings. */
@Getter
@Accessors(fluent = true)
@NoArgsConstructor
@AllArgsConstructor
public final class IdentityProperties {

  @Value("${trellis.identity.access-token-ttl:PT15M}")
  private Duration accessTokenTtl;

  @Value("${trellis.identity.refresh-token-ttl:P30D}")
  private Duration refreshTokenTtl;

  @Value("${trellis.identity.verify-email-token-ttl:PT30M}")
  private Duration verifyEmailTokenTtl;

  @Value("${trellis.identity.reset-password-code-ttl:PT15M}")
  private Duration resetPasswordCodeTtl;

  @Value("${trellis.identity.bcrypt-strength:10}")
  private int bcryptStrength;

  @Value("${trellis.identity.default-roles:learner}")
  private List<String> defaultRoles;

  @Value("${trellis.identity.verify-email-uri:http://localhost:13000/verify-email}")
  private URI verifyEmailUri;

  /** The web app's address; account mail names its sign-in and reset-password pages under it. */
  @Value("${trellis.identity.web-uri:http://localhost:13000}")
  private URI webUri;

  @Value("${trellis.identity.mail-from:no-reply@example.test}")
  private String mailFrom;

  /**
   * Accounts that may still sign in with a password while password sign-in is disabled, so an
   * administrator is never locked out of the settings that disabled it.
   */
  @Value("${trellis.identity.break-glass-emails:}")
  private List<String> breakGlassEmails = List.of();
}

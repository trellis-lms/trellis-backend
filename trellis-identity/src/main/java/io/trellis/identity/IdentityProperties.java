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

  @Value("${trellis.identity.bcrypt-strength:12}")
  private int bcryptStrength;

  @Value("${trellis.identity.default-roles:learner,instructor}")
  private List<String> defaultRoles;

  @Value("${trellis.identity.verify-email-uri:http://localhost:13000/verify-email}")
  private URI verifyEmailUri;

  @Value("${trellis.identity.mail-from:no-reply@example.test}")
  private String mailFrom;

  /**
   * Operator declaration that the Google identity provider is set up in the OIDC provider. A JWT
   * key source alone does not prove it, and an administrator must not be able to disable password
   * sign-in in favour of a method that cannot work.
   */
  @Value("${trellis.identity.google-idp-configured:false}")
  private boolean googleIdpConfigured;

  /**
   * Accounts that may still sign in with a password while password sign-in is disabled, so an
   * administrator is never locked out of the settings that disabled it.
   */
  @Value("${trellis.identity.break-glass-emails:}")
  private List<String> breakGlassEmails = List.of();
}

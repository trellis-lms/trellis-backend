package io.trellis.app.support;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.IdentityProperties;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.domain.session.NewUserSession;
import io.trellis.identity.domain.session.SessionClientMetadata;
import io.trellis.identity.domain.token.TokenType;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.NewUser;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import io.trellis.platform.security.ExternalPrincipal;
import io.trellis.platform.security.ExternalPrincipalKind;
import io.trellis.platform.security.ExternalPrincipalResolver;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@RequiredArgsConstructor
public class IdentityFixtures {
  public static final String PASSWORD = "Valid-test-password-42!";
  private final UserRepository users;
  private final UserSessionRepository sessions;
  private final PasswordHasher passwords;
  private final PlatformTransactionManager manager;
  private final Clock clock;
  private final TokenCodec tokens;
  private final IdentityProperties properties;
  private final ExternalPrincipalResolver principals;

  public Long nativeUser(final UserStatus status) {
    return nativeUser(status, UUID.randomUUID() + "@example.test", "Native user");
  }

  public Long nativeUser(final UserStatus status, final String email, final String displayName) {
    val now = clock.instant();
    return tx().execute(
            tx ->
                users
                    .createUser(
                        new NewUser(
                            UserType.USER,
                            email,
                            displayName,
                            status,
                            status == UserStatus.ACTIVE ? now : null,
                            now,
                            now),
                        passwords.hash(PASSWORD))
                    .id());
  }

  /** The users row an identity-provider token for this subject (and the test issuer) maps to. */
  /**
   * The one break-glass account of the shared context, whose address is configured: several tests
   * need it, so it is created once.
   */
  public Long recoveryAccount() {
    return users
        .credentialsByEmail(new EmailAddress(SecurityTestContext.RECOVERY_EMAIL))
        .map(credentials -> credentials.user().id())
        .orElseGet(
            () ->
                nativeUser(
                    UserStatus.ACTIVE, SecurityTestContext.RECOVERY_EMAIL, "Recovery account"));
  }

  public Long externalUser(final String subject) {
    return principals.resolve(
        new ExternalPrincipal(
            ExternalPrincipalKind.USER, TestJwtIssuer.ISSUER, subject, "External user", null));
  }

  /** The users row an identity-provider service token for this client id maps to. */
  public Long externalService(final String clientId) {
    return principals.resolve(
        new ExternalPrincipal(
            ExternalPrincipalKind.SERVICE, TestJwtIssuer.ISSUER, clientId, null, null));
  }

  /** A machine account: it has a row and an email but, like the dev worker, no way to sign in. */
  public Long serviceUser() {
    val now = clock.instant();
    return tx().execute(
            tx ->
                users
                    .createUser(
                        new NewUser(
                            UserType.SERVICE,
                            UUID.randomUUID() + "@example.test",
                            "Service user",
                            UserStatus.ACTIVE,
                            now,
                            now,
                            now),
                        passwords.hash(PASSWORD))
                    .id());
  }

  public NativeSession session(final UserStatus status) {
    return signIn(nativeUser(status));
  }

  /** A session of an existing account, opened at the current time of the test clock. */
  public NativeSession signIn(final Long userId) {
    val access = tokens.issue(TokenType.ACCESS);
    val refresh = tokens.issue(TokenType.REFRESH);
    val now = clock.instant();
    val accessExpiry = now.plus(properties.accessTokenTtl());
    tx().executeWithoutResult(
            tx ->
                sessions.createSession(
                    new NewUserSession(
                        userId,
                        access.hash(),
                        refresh.hash(),
                        accessExpiry,
                        now.plus(properties.refreshTokenTtl()),
                        now,
                        SessionClientMetadata.NONE)));
    return new NativeSession(userId, access, refresh, accessExpiry);
  }

  public void revoke(final NativeSession session) {
    tx().executeWithoutResult(
            tx -> sessions.endSessionsForPasswordReset(session.userId(), clock.instant()));
  }

  public record NativeSession(
      Long userId,
      TokenCodec.SecretToken access,
      TokenCodec.SecretToken refresh,
      Instant accessExpiry) {}

  public TransactionTemplate tx() {
    return new TransactionTemplate(manager);
  }

  public String email(final Long id) {
    return users.userById(id).orElseThrow().email();
  }

  public static RequestContext context() {
    return RequestContext.builder()
        .correlationId("test-" + UUID.randomUUID())
        .requestTime(Instant.now())
        .build();
  }
}

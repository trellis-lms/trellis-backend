package io.trellis.identity.infrastructure.messaging;

import io.trellis.identity.IdentityMailProperties;
import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.application.port.UserMailSender;
import io.trellis.identity.application.view.IdentityMail;
import io.trellis.identity.application.view.IdentityMailKind;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.infrastructure.persistence.mail.IdentityMailJobEntity;
import io.trellis.identity.infrastructure.persistence.mail.IdentityMailJobRepository;
import java.time.Clock;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
@RequiredArgsConstructor
public class QueuedUserMailSender implements UserMailSender {
  private static final String SCOPE_SEPARATOR = ":";
  private final IdentityMailJobRepository jobs;
  private final IdentityMailCipher cipher;
  private final IdentityMailProperties properties;
  private final TokenCodec tokens;
  private final Clock clock;

  @Override
  public void sendEmailVerification(String email, String token, Locale locale) {
    enqueue(
        new IdentityMail(IdentityMailKind.VERIFY_EMAIL, email, null, token, locale.toLanguageTag()),
        tokens.hash(token));
  }

  @Override
  public void sendEmailChangeVerification(
      final String email, final String token, final Locale locale) {
    enqueue(
        new IdentityMail(
            IdentityMailKind.VERIFY_NEW_EMAIL, email, null, token, locale.toLanguageTag()),
        tokens.hash(token));
  }

  @Override
  public void sendPasswordResetCode(String email, String displayName, String code, Locale locale) {
    enqueue(
        new IdentityMail(
            IdentityMailKind.RESET_PASSWORD, email, displayName, code, locale.toLanguageTag()),
        codeHash(email, code));
  }

  @Override
  public void sendFinishSignUpCode(final String email, final String code, final Locale locale) {
    enqueue(
        new IdentityMail(
            IdentityMailKind.FINISH_SIGN_UP, email, null, code, locale.toLanguageTag()),
        codeHash(email, code));
  }

  @Override
  public void sendAccountExistsNotice(
      final String email,
      final String displayName,
      final boolean googleOnly,
      final String noticeToken,
      final Locale locale) {
    final IdentityMailKind kind =
        googleOnly ? IdentityMailKind.ACCOUNT_EXISTS_GOOGLE : IdentityMailKind.ACCOUNT_EXISTS;
    enqueue(
        new IdentityMail(kind, email, displayName, noticeToken, locale.toLanguageTag()),
        tokens.hash(noticeToken));
  }

  @Override
  public void sendPasswordSetNotice(
      final String email, final String displayName, final String noticeToken, final Locale locale) {
    enqueue(
        new IdentityMail(
            IdentityMailKind.PASSWORD_SET, email, displayName, noticeToken, locale.toLanguageTag()),
        tokens.hash(noticeToken));
  }

  private String codeHash(final String email, final String code) {
    return tokens.hash(EmailAddress.of(email).value() + SCOPE_SEPARATOR + code);
  }

  private void enqueue(IdentityMail mail, String actionHash) {
    IdentityMailJobEntity job = new IdentityMailJobEntity();
    job.setActionHash(actionHash);
    job.setKeyVersion(properties.keyVersion());
    job.setPayload(cipher.encrypt(mail));
    job.setNextAttemptAt(clock.instant());
    job.setCreatedAt(clock.instant());
    jobs.save(job);
  }
}

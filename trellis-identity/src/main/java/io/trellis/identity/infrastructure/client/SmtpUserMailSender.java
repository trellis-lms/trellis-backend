package io.trellis.identity.infrastructure.client;

import io.trellis.identity.IdentityProperties;
import io.trellis.identity.application.port.IdentityMailDelivery;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/** SMTP adapter for one-time user actions. */
@Component
@RequiredArgsConstructor
public class SmtpUserMailSender implements IdentityMailDelivery {
  private static final String TOKEN_PARAMETER = "token";
  private static final String SIGN_IN_PAGE = "login";
  private static final String RESET_PASSWORD_PAGE = "reset-password";

  private final JavaMailSender mail;
  private final IdentityProperties properties;

  @Override
  public void sendEmailVerification(String email, String token, Locale locale) {
    send(
        email,
        IdentityMailContent.verification(
            locale,
            actionUri(properties.verifyEmailUri(), token),
            properties.verifyEmailTokenTtl()));
  }

  @Override
  public void sendPasswordResetCode(String email, String displayName, String code, Locale locale) {
    send(
        email,
        IdentityMailContent.passwordReset(
            locale, displayName, code, properties.resetPasswordCodeTtl()));
  }

  @Override
  public void sendFinishSignUpCode(final String email, final String code, final Locale locale) {
    send(
        email,
        IdentityMailContent.finishSignUp(
            locale, code, webPage(RESET_PASSWORD_PAGE), properties.resetPasswordCodeTtl()));
  }

  @Override
  public void sendAccountExistsNotice(
      final String email,
      final String displayName,
      final boolean googleOnly,
      final String noticeToken,
      final Locale locale) {
    send(
        email,
        IdentityMailContent.accountExists(locale, displayName, googleOnly, webPage(SIGN_IN_PAGE)));
  }

  @Override
  public void sendPasswordSetNotice(
      final String email, final String displayName, final String noticeToken, final Locale locale) {
    send(email, IdentityMailContent.passwordSet(locale, displayName, webPage(SIGN_IN_PAGE)));
  }

  private URI webPage(final String page) {
    return UriComponentsBuilder.fromUri(properties.webUri()).pathSegment(page).build().toUri();
  }

  private void send(String recipient, IdentityMailContent content) {
    final MimeMessage message = mail.createMimeMessage();
    try {
      final MimeMessageHelper helper =
          new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
      helper.setFrom(properties.mailFrom());
      helper.setTo(recipient);
      helper.setSubject(content.subject());
      helper.setText(content.text(), content.html());
    } catch (MessagingException invalid) {
      throw new MailPreparationException(invalid);
    }
    mail.send(message);
  }

  private static URI actionUri(URI base, String token) {
    return UriComponentsBuilder.fromUri(base)
        .queryParam(TOKEN_PARAMETER, token)
        .build()
        .encode()
        .toUri();
  }
}

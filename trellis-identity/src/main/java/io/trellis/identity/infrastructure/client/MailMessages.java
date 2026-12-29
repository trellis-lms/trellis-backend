package io.trellis.identity.infrastructure.client;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

final class MailMessages {
  private MailMessages() {}

  static MimeMessage message(
      final JavaMailSender sender,
      final String fromName,
      final String fromAddress,
      final String recipient,
      final IdentityMailContent content) {
    final MimeMessage message = sender.createMimeMessage();
    try {
      final MimeMessageHelper helper =
          new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
      helper.setFrom(fromAddress, fromName);
      helper.setTo(recipient);
      helper.setSubject(content.subject());
      helper.setText(content.text(), content.html());
    } catch (MessagingException | UnsupportedEncodingException invalid) {
      throw new MailPreparationException(invalid);
    }
    return message;
  }
}

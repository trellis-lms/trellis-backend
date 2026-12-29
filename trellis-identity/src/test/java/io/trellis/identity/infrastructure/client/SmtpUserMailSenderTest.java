package io.trellis.identity.infrastructure.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.identity.IdentityProperties;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mail.javamail.JavaMailSenderImpl;

class SmtpUserMailSenderTest {
  private static final String LINK = "https://app.example.test/verify-email?token=raw-token";

  private final List<MimeMessage> sent = new ArrayList<>();
  private final SmtpUserMailSender sender =
      new SmtpUserMailSender(
          new JavaMailSenderImpl() {
            @Override
            protected void doSend(final MimeMessage[] messages, final Object[] originals) {
              sent.addAll(List.of(messages));
            }
          },
          new IdentityProperties(
              null,
              null,
              Duration.ofMinutes(30),
              Duration.ofMinutes(15),
              10,
              List.of(),
              URI.create("https://app.example.test/verify-email"),
              "Trellis <no-reply@example.test>",
              List.of()));

  @ParameterizedTest
  @CsvSource({
    "vi-VN,Xác minh email Trellis của bạn",
    "zh-CN,验证您的 Trellis 邮箱",
    "en-US,Verify your Trellis email",
    "fr-FR,Verify your Trellis email"
  })
  void verificationMailIsWrittenInTheReadersLanguage(final String language, final String subject)
      throws Exception {
    // When
    sender.sendEmailVerification(
        "learner@example.test", "raw-token", Locale.forLanguageTag(language));

    // Then
    val message = sent.getFirst();
    assertEquals(subject, message.getSubject());
    assertEquals("Trellis <no-reply@example.test>", message.getFrom()[0].toString());
    assertTrue(body(message, "text/plain").contains(LINK));
    assertTrue(body(message, "text/html").contains("href=\"" + LINK + "\""));
    assertTrue(body(message, "text/html").contains("30"));
  }

  @Test
  void resetMailCarriesTheCodeAndEscapesTheName() throws Exception {
    // When
    sender.sendPasswordResetCode(
        "learner@example.test", "<a href=x>Lan</a>", "PW-1234-5678-9ABC", Locale.ENGLISH);

    // Then
    val html = body(sent.getFirst(), "text/html");
    assertTrue(html.contains("PW-1234-5678-9ABC"));
    assertTrue(html.contains("15 minutes"));
    assertFalse(html.contains("<a href=x>"));
  }

  private static String body(final MimeMessage message, final String type) throws Exception {
    message.saveChanges();
    return find(message, type);
  }

  private static String find(final Part part, final String type) throws Exception {
    if (part.isMimeType(type)) {
      return (String) part.getContent();
    }
    if (part.getContent() instanceof final Multipart multipart) {
      for (int index = 0; index < multipart.getCount(); index++) {
        val found = find(multipart.getBodyPart(index), type);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }
}

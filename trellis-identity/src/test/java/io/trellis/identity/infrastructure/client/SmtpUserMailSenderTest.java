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
  private final JavaMailSenderImpl mail =
      new JavaMailSenderImpl() {
        @Override
        protected void doSend(final MimeMessage[] messages, final Object[] originals) {
          sent.addAll(List.of(messages));
        }
      };

  private final SmtpUserMailSender sender =
      new SmtpUserMailSender(
          () -> new OutgoingMail.Current(mail, "Trellis", "no-reply@example.test"),
          new IdentityProperties(
              null,
              null,
              Duration.ofMinutes(30),
              Duration.ofMinutes(15),
              10,
              List.of(),
              URI.create("https://app.example.test/verify-email"),
              URI.create("https://app.example.test"),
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

  @ParameterizedTest
  @CsvSource({
    "vi-VN,false,Bạn đã có tài khoản Trellis,Quên mật khẩu",
    "vi-VN,true,Bạn đã có tài khoản Trellis,Tiếp tục với Google",
    "zh-CN,false,您已经拥有 Trellis 账户,忘记密码",
    "zh-CN,true,您已经拥有 Trellis 账户,使用 Google 继续",
    "en-US,false,You already have a Trellis account,Forgot password",
    "en-US,true,You already have a Trellis account,Continue with Google"
  })
  void accountExistsNoticeNamesTheWayInAndNeverItsToken(
      final String language, final boolean googleOnly, final String subject, final String wayIn)
      throws Exception {
    // When
    sender.sendAccountExistsNotice(
        "learner@example.test",
        "<a href=x>Lan</a>",
        googleOnly,
        "notice-token",
        Locale.forLanguageTag(language));

    // Then
    val message = sent.getFirst();
    val text = body(message, "text/plain");
    val html = body(message, "text/html");
    assertEquals(subject, message.getSubject());
    assertTrue(text.contains(wayIn), text);
    assertEquals(googleOnly, text.contains("Google"));
    assertTrue(html.contains("href=\"https://app.example.test/login\""));
    assertFalse(html.contains("<a href=x>"));
    assertFalse(text.contains("notice-token") || html.contains("notice-token"));
  }

  @ParameterizedTest
  @CsvSource({
    "vi-VN,Hoàn tất tạo tài khoản Trellis",
    "zh-CN,完成创建您的 Trellis 账户",
    "en-US,Finish creating your Trellis account"
  })
  void finishSignUpMailCarriesTheCodeBesideALinkThatDoesNot(
      final String language, final String subject) throws Exception {
    // When
    sender.sendFinishSignUpCode(
        "learner@example.test", "PW-1234-5678-9ABC", Locale.forLanguageTag(language));

    // Then
    val message = sent.getFirst();
    val html = body(message, "text/html");
    assertEquals(subject, message.getSubject());
    assertTrue(body(message, "text/plain").contains("PW-1234-5678-9ABC"));
    assertTrue(html.contains("<strong>PW-1234-5678-9ABC</strong>"));
    assertTrue(html.contains("href=\"https://app.example.test/reset-password\""));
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

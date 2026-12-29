package io.trellis.app.security;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.assessment.application.question.port.AnswerKeyCipher;
import io.trellis.assessment.infrastructure.security.AesGcmAnswerKeyCipher;
import io.trellis.identity.IdentityMailProperties;
import io.trellis.identity.application.view.IdentityMail;
import io.trellis.identity.application.view.IdentityMailKind;
import io.trellis.identity.infrastructure.messaging.IdentityMailCipher;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

/**
 * Values sealed by the two ciphers before they shared a key ring. Rows and queued mail like these
 * are already stored, so a change to the ring that cannot open them is a data loss.
 */
class SealedValueCompatibilityTest {
  private static final String ANSWER_KEY = "v1:ZGV2LW9ubHktYW5zd2VyLWtleS0wMTIzNDU2Nzg5YWI=";
  private static final String ANSWER_NONCE = "EN9JF/xCU5eq5HfQ";
  private static final String ANSWER_CIPHERTEXT =
      "CuYZ2SOdQ0WcY9N9xF7XzHPTI6AYxJgihO7ZHEMxf8El3YjJKMoHWY1q";
  private static final String MAIL_KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
  private static final String MAIL_PAYLOAD =
      "GZ2WIh9AOZX3/Ugr.qnghzrCFhJCza4+sU9iXkYYUWeqk+wG6vZdfCfmP3gG/lVEKl/jRlmh6WJwUM1BF4v3TbPwACG50Cx9x1C9i7bJsrX5YjbIw21EVBOs9qK1v835SOBitxAzE8PvShVaYmb7+CFaBnXh41eoMeoN+JcnMsg859k3Ei+X2tRI=";

  @Test
  void anAnswerKeySealedBeforeTheRingWasSharedStillOpens() {
    // Given
    val cipher = new AesGcmAnswerKeyCipher("v1", List.of(ANSWER_KEY));
    val sealed =
        new AnswerKeyCipher.Sealed(
            "v1",
            Base64.getDecoder().decode(ANSWER_NONCE),
            Base64.getDecoder().decode(ANSWER_CIPHERTEXT));

    // When & Then
    assertEquals("{\"correctOptionIds\":[\"A\"]}", cipher.open(7L, 1, sealed));
  }

  @Test
  void mailQueuedBeforeTheRingWasSharedStillOpens() {
    // Given
    val properties = new IdentityMailProperties();
    ReflectionTestUtils.setField(properties, "encryptionKey", MAIL_KEY);
    ReflectionTestUtils.setField(properties, "keyVersion", "v1");
    val cipher =
        new IdentityMailCipher(properties, new SecureRandom(), JsonMapper.builder().build());

    // When
    val mail = cipher.decrypt("v1", MAIL_PAYLOAD);

    // Then
    assertEquals(
        new IdentityMail(
            IdentityMailKind.VERIFY_EMAIL,
            "user@example.test",
            "Display name",
            "secret-link-token",
            null),
        mail);
  }
}

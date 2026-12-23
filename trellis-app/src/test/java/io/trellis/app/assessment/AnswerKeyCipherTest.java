package io.trellis.app.assessment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.infrastructure.security.AesGcmAnswerKeyCipher;
import java.util.List;
import lombok.val;
import org.junit.jupiter.api.Test;

class AnswerKeyCipherTest {
  private static final String OLD = "v1:ZGV2LW9ubHktYW5zd2VyLWtleS0wMTIzNDU2Nzg5YWI=";
  private static final String NEW = "v2:MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
  private static final String ANSWER = "{\"correctOptionIds\":[\"A\"]}";

  @Test
  void aRotatedRingSealsWithTheActiveKeyAndStillOpensOldValues() {
    // Given
    val before = new AesGcmAnswerKeyCipher("v1", List.of(OLD));
    val sealed = before.seal(7L, 1, ANSWER);

    // When
    val after = new AesGcmAnswerKeyCipher("v2", List.of(OLD, NEW));

    // Then
    assertEquals(ANSWER, after.open(7L, 1, sealed));
    assertEquals("v2", after.seal(7L, 2, ANSWER).keyId());
  }

  @Test
  void anUnlistedKeyIdAndAnotherRowsValueAreRefused() {
    // Given
    val old = new AesGcmAnswerKeyCipher("v1", List.of(OLD));
    val sealed = old.seal(7L, 1, ANSWER);
    val dropped = new AesGcmAnswerKeyCipher("v2", List.of(NEW));

    // When & Then
    val unknown = assertThrows(IllegalStateException.class, () -> dropped.open(7L, 1, sealed));
    assertEquals(AssessmentMessages.ANSWER_KEY_UNKNOWN.formatted("v1"), unknown.getMessage());
    assertThrows(IllegalStateException.class, () -> old.open(8L, 1, sealed));
  }

  @Test
  void aRingWithoutItsActiveKeyDoesNotStart() {
    // When & Then
    assertThrows(IllegalStateException.class, () -> new AesGcmAnswerKeyCipher("v1", List.of()));
    assertThrows(IllegalStateException.class, () -> new AesGcmAnswerKeyCipher("v2", List.of(OLD)));
  }
}

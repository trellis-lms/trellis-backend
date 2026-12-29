package io.trellis.identity.domain.feedback;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PagePathTest {
  @ParameterizedTest
  @CsvSource({
    "/t/K7Q4MP, /t/:code",
    "/vi/t/K7Q4MP/take, /vi/t/:code/take",
    "/zh-CN/t/234567?x=1#y, /zh-CN/t/:code",
    "/vi/learn/classes/12, /vi/learn/classes/12",
    "/learn/t/shirt, /learn/t/shirt",
    "/t, /t",
  })
  void keepsNoExamLinkCode(final String raw, final String kept) {
    assertEquals(kept, PagePath.withoutSecrets(raw));
  }
}

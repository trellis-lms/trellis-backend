package io.trellis.learningcontent.domain.review.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LemmasTest {

  @ParameterizedTest
  @CsvSource({
    "passions, en, passion",
    "Stories, en, story",
    "boxes, en, box",
    "glasses, en, glass",
    "children, en, child",
    "knives, en, knife",
    "bus, en, bus",
    "gas, en, gas",
    "ice creams, en-US, ice cream",
    "running, en, running",
    "Đồ  ăn, vi, đồ ăn",
    "chats, fr, chats"
  })
  void englishPluralsGoToTheirSingularAndOtherWordsStayAsWritten(
      final String surface, final String language, final String lemma) {
    assertEquals(lemma, Lemmas.of(surface, language));
  }
}

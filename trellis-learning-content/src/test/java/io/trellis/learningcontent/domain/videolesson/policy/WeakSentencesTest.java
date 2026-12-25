package io.trellis.learningcontent.domain.videolesson.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.learningcontent.domain.videolesson.model.SentenceFigures;
import java.util.List;
import lombok.val;
import org.junit.jupiter.api.Test;

class WeakSentencesTest {

  @Test
  void takesEnoughTriersWithEnoughWeakOnesWorstShareThenLowestAverageThenVideoOrder() {
    // Given
    val figures =
        List.of(
            figures(0, 2, 2, 10.0), // too few tried it
            figures(1, 3, 1, 10.0), // too few did badly
            figures(2, 4, 2, 30.0),
            figures(3, 3, 3, 90.0),
            figures(4, 4, 2, null),
            figures(5, 4, 2, 30.0));

    // Then
    assertEquals(List.of(3, 2, 5, 4), WeakSentences.of(figures));
  }

  private static SentenceFigures figures(
      final int cueIndex, final int practised, final int weak, final Double average) {
    return new SentenceFigures(cueIndex, practised, 0, weak, average);
  }
}

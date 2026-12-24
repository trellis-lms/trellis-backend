package io.trellis.learningcontent.domain.review.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class StudyMinutesTest {

  @Test
  void timeSpentIsRoundedToTheNearestMinuteAndAtLeastOne() {
    // When & Then
    assertEquals(
        List.of(1, 1, 2),
        List.of(StudyMinutes.spent(0), StudyMinutes.spent(89_999), StudyMinutes.spent(90_000)));
  }

  @Test
  void theExpectedTimeIsRoundedUpAndTakesTenSecondsACardBeforeThereIsHistory() {
    // When & Then
    assertEquals(
        List.of(0, 1, 2, 3),
        List.of(
            StudyMinutes.expected(0, null),
            StudyMinutes.expected(1, 0.0),
            StudyMinutes.expected(7, null),
            StudyMinutes.expected(3, 60_000.0)));
  }
}

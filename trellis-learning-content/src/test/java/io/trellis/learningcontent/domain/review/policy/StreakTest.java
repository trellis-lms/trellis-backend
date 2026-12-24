package io.trellis.learningcontent.domain.review.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.val;
import org.junit.jupiter.api.Test;

class StreakTest {
  private static final LocalDate TODAY = LocalDate.of(2027, 1, 15);

  @Test
  void noStudyDayIsNoStreak() {
    // When
    val streak = Streak.of(Set.of(), TODAY);

    // Then
    assertEquals(0, streak);
  }

  @Test
  void theDaysInARowEndingTodayAreCounted() {
    // Given
    val days = Set.of(TODAY, TODAY.minusDays(1), TODAY.minusDays(2), TODAY.minusDays(4));

    // When
    val streak = Streak.of(days, TODAY);

    // Then
    assertEquals(3, streak);
  }

  @Test
  void aDayNotStudiedYetKeepsTheStreakOfYesterday() {
    // Given
    val days = Set.of(TODAY.minusDays(1), TODAY.minusDays(2));

    // When
    val streak = Streak.of(days, TODAY);

    // Then
    assertEquals(2, streak);
  }

  @Test
  void aMissedDayEndsTheStreak() {
    // Given
    val days = Set.of(TODAY.minusDays(2), TODAY.minusDays(3));

    // When
    val streak = Streak.of(days, TODAY);

    // Then
    assertEquals(0, streak);
  }

  @Test
  void theCountStopsAtFourHundredDays() {
    // Given
    val days = IntStream.rangeClosed(0, 450).mapToObj(TODAY::minusDays).collect(Collectors.toSet());

    // When
    val streak = Streak.of(days, TODAY);

    // Then
    assertEquals(400, streak);
  }
}

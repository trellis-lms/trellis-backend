package io.trellis.app.assessment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.assessment.api.dto.PaperStatus;
import io.trellis.assessment.domain.attempt.policy.AddressMask;
import io.trellis.assessment.domain.grading.model.GradeItem;
import io.trellis.assessment.domain.grading.policy.HandMarking;
import io.trellis.assessment.domain.grading.policy.PaperStanding;
import java.math.BigDecimal;
import java.util.List;
import lombok.val;
import org.junit.jupiter.api.Test;

/** Which paper counts and opens, what a paper's state is, and the rules of a hand score. */
class HandMarkingPolicyTest {
  private static final BigDecimal TWO = new BigDecimal("2.00");

  @Test
  void theHighestMarkedPaperCountsAndTheEarlierOneOnATie() {
    val papers = List.of(paper(1, "7", false), paper(2, "7.00", false), paper(3, "9", true));

    assertEquals(1, PaperStanding.counted(papers).orElseThrow().number());
    assertEquals(
        2,
        PaperStanding.counted(List.of(paper(1, "5", false), paper(2, "6", false)))
            .orElseThrow()
            .number());
    assertTrue(PaperStanding.counted(List.of(paper(1, "5", true))).isEmpty());
  }

  @Test
  void theNewestPaperOpensWhileItWaitsAndElseTheCountedOne() {
    val waiting = List.of(paper(1, "8", false), paper(2, "1", true));
    val marked = List.of(paper(1, "8", false), paper(2, "1", false));
    val olderWaits = List.of(paper(1, "8", true), paper(2, "1", false));

    assertEquals(2, PaperStanding.opened(waiting).orElseThrow().number());
    assertEquals(1, PaperStanding.opened(marked).orElseThrow().number());
    assertEquals(2, PaperStanding.opened(olderWaits).orElseThrow().number());
    assertTrue(PaperStanding.opened(List.of()).isEmpty());
  }

  @Test
  void aPaperIsWaitingReadyReleasedOrChanged() {
    val seven = new BigDecimal("7");

    assertEquals(PaperStatus.TO_MARK, PaperStanding.status(true, seven, null));
    assertEquals(PaperStatus.READY, PaperStanding.status(false, seven, null));
    assertEquals(PaperStatus.RELEASED, PaperStanding.status(false, seven, new BigDecimal("7.00")));
    assertEquals(PaperStatus.CHANGED, PaperStanding.status(false, seven, BigDecimal.ONE));
  }

  @Test
  void aStudentIsToldOfTheFirstReleaseAndOfAnotherScore() {
    val seven = new BigDecimal("7");

    assertTrue(PaperStanding.tellsStudent(null, seven));
    assertTrue(PaperStanding.tellsStudent(BigDecimal.ONE, seven));
    assertFalse(PaperStanding.tellsStudent(new BigDecimal("7.00"), seven));
  }

  @Test
  void pointsLieBetweenZeroAndTheMaximumWithAtMostTwoDecimals() {
    assertTrue(HandMarking.fits(BigDecimal.ZERO, TWO));
    assertTrue(HandMarking.fits(new BigDecimal("1.750"), TWO));
    assertTrue(HandMarking.fits(TWO, TWO));
    assertFalse(HandMarking.fits(new BigDecimal("1.755"), TWO));
    assertFalse(HandMarking.fits(new BigDecimal("2.01"), TWO));
    assertFalse(HandMarking.fits(new BigDecimal("-0.01"), TWO));
  }

  @Test
  void onlyAChangeOfAGivenScoreOrItsCommentNeedsAReason() {
    val waiting = item(null, null);
    val scored = item("1", "Good");

    assertFalse(HandMarking.needsReason(List.of(waiting), List.of(item("1", "Good"))));
    assertFalse(HandMarking.needsReason(List.of(scored), List.of(item("1.00", "Good"))));
    assertTrue(HandMarking.needsReason(List.of(scored), List.of(item("2", "Good"))));
    assertTrue(HandMarking.needsReason(List.of(scored), List.of(item("1", "Better"))));
    assertNull(HandMarking.comment("   "));
    assertEquals("Good", HandMarking.comment(" Good "));
  }

  @Test
  void anAddressKeepsItsNetworkOnly() {
    assertEquals("203.0.113.*", AddressMask.mask("203.0.113.57"));
    assertEquals("2001:db8:0:1:*", AddressMask.mask("2001:db8:0:1:aaaa:bbbb:cccc:dddd"));
    assertEquals("0:0:0:0:*", AddressMask.mask("::1"));
    assertNull(AddressMask.mask(null));
    assertNull(AddressMask.mask("unknown"));
  }

  private static PaperStanding.Candidate paper(
      final int number, final String score, final boolean waiting) {
    return new PaperStanding.Candidate((long) number, number, new BigDecimal(score), waiting);
  }

  private static GradeItem item(final String points, final String feedback) {
    return new GradeItem(1L, points == null ? null : new BigDecimal(points), TWO, feedback);
  }
}

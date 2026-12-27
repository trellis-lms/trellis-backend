package io.trellis.learningcontent.domain.video.value;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import lombok.val;
import org.junit.jupiter.api.Test;

class StudyDayTest {
  private static final ZoneId HO_CHI_MINH = ZoneId.of("Asia/Ho_Chi_Minh");
  private static final LocalDate NIGHT = LocalDate.of(2026, 12, 20);

  @Test
  void theStudyDayChangesAt4amLocalTime() {
    // Given
    val beforeFour = ZonedDateTime.of(NIGHT.plusDays(1).atTime(3, 59), HO_CHI_MINH).toInstant();
    val afterFour = ZonedDateTime.of(NIGHT.plusDays(1).atTime(4, 1), HO_CHI_MINH).toInstant();

    // When / Then
    assertEquals(NIGHT, StudyDay.of(beforeFour, HO_CHI_MINH));
    assertEquals(NIGHT.plusDays(1), StudyDay.of(afterFour, HO_CHI_MINH));
  }

  @Test
  void theNextStartIsThe4amAfterTheInstant() {
    // Given: 03:59 and 04:01 local are on two study days, so their next starts differ by a day.
    val beforeFour = ZonedDateTime.of(NIGHT.plusDays(1).atTime(3, 59), HO_CHI_MINH).toInstant();
    val afterFour = ZonedDateTime.of(NIGHT.plusDays(1).atTime(4, 1), HO_CHI_MINH).toInstant();

    // When / Then
    assertEquals(
        Instant.parse("2026-12-20T21:00:00Z"), StudyDay.nextStart(beforeFour, HO_CHI_MINH));
    assertEquals(Instant.parse("2026-12-21T21:00:00Z"), StudyDay.nextStart(afterFour, HO_CHI_MINH));
  }

  @Test
  void theBoundaryStaysAt4amAcrossADaylightSavingChange() {
    // Given: Europe/Berlin moves its clocks forward on 2027-03-28, from +01:00 to +02:00.
    val berlin = ZoneId.of("Europe/Berlin");
    val night = Instant.parse("2027-03-27T12:00:00Z");

    // When
    val next = StudyDay.nextStart(night, berlin);

    // Then
    assertEquals(Instant.parse("2027-03-28T02:00:00Z"), next);
    assertEquals(LocalDate.of(2027, 3, 27), StudyDay.of(next.minusSeconds(1), berlin));
    assertEquals(LocalDate.of(2027, 3, 28), StudyDay.of(next, berlin));
  }

  @Test
  void anUnsupportedStoredZoneIsReadAsTheDefault() {
    // Given / When / Then: an offset means the opposite to Postgres, so it is not taken.
    for (val name : new String[] {"+07:00", "Mars/Olympus", null}) {
      assertEquals(ZoneId.of(StudyTimeZones.DEFAULT), StudyTimeZones.zoneOf(name));
    }
    assertEquals(HO_CHI_MINH, StudyTimeZones.zoneOf("Asia/Ho_Chi_Minh"));
  }
}

package io.trellis.learningcontent.domain.video.value;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * The study day: it starts at 04:00 in the learner's time zone, so a session after midnight still
 * counts for the evening before. Wall-clock based, like its SQL twin {@code ((t AT TIME ZONE z) -
 * INTERVAL '4 hours')::date} that the forecast groups by. The one place that decides it.
 */
public final class StudyDay {
  public static final LocalTime STARTS_AT = LocalTime.of(4, 0);

  private StudyDay() {}

  public static LocalDate of(final Instant instant, final ZoneId zone) {
    return LocalDateTime.ofInstant(instant, zone).minusHours(STARTS_AT.getHour()).toLocalDate();
  }

  /** The instant the study day {@code date} begins. */
  public static Instant start(final LocalDate date, final ZoneId zone) {
    return date.atTime(STARTS_AT).atZone(zone).toInstant();
  }

  /** The instant the study day after the one holding {@code instant} begins. */
  public static Instant nextStart(final Instant instant, final ZoneId zone) {
    return start(of(instant, zone).plusDays(1), zone);
  }
}

package io.trellis.learningcontent.domain.video.value;

import java.time.ZoneId;

/**
 * The time zones a learner may study in. The zone is read twice, by {@link ZoneId} here and by
 * {@code AT TIME ZONE} in SQL, so only names that mean the same to both are supported. Postgres
 * reads an offset such as {@code +07:00} or {@code GMT+7} with the POSIX sign, which is the reverse
 * of Java's, and it reads a bare abbreviation such as {@code CET} as a fixed offset. Region names,
 * which contain a slash, and {@code UTC} have neither problem.
 */
public final class StudyTimeZones {
  /** What a learner studies in until their own zone is known. */
  public static final String DEFAULT = "UTC";

  public static final String REGION_SEPARATOR = "/";
  // Java's copies of the System V rules; Postgres does not ship them.
  public static final String SYSTEM_V_PREFIX = "SystemV/";

  private StudyTimeZones() {}

  /** The one reading of a stored zone: an unsupported name is read as {@link #DEFAULT}. */
  public static ZoneId zoneOf(final String name) {
    return ZoneId.of(isSupported(name) ? name : DEFAULT);
  }

  public static boolean isSupported(final String name) {
    return name != null
        && ZoneId.getAvailableZoneIds().contains(name)
        && (DEFAULT.equals(name)
            || name.contains(REGION_SEPARATOR) && !name.startsWith(SYSTEM_V_PREFIX));
  }
}

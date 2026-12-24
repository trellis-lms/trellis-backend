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
  private static final String UTC = "UTC";
  private static final String REGION_SEPARATOR = "/";
  // Java's copies of the System V rules; Postgres does not ship them.
  private static final String SYSTEM_V_PREFIX = "SystemV/";

  private StudyTimeZones() {}

  public static boolean isSupported(final String name) {
    return name != null
        && ZoneId.getAvailableZoneIds().contains(name)
        && (UTC.equals(name)
            || name.contains(REGION_SEPARATOR) && !name.startsWith(SYSTEM_V_PREFIX));
  }
}

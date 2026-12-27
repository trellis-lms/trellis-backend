package io.trellis.learningcontent.infrastructure.persistence.review;

import io.trellis.learningcontent.domain.video.value.StudyDay;
import io.trellis.learningcontent.domain.video.value.StudyTimeZones;

/** The SQL half of {@link StudyDay} and {@link StudyTimeZones}. */
public final class StudyDaySql {
  /** Taken off a local timestamp before it is cast to a date. */
  public static final String SHIFT = " - INTERVAL '" + StudyDay.STARTS_AT_HOUR + " hours'";

  /**
   * The zone of {@code video_learner v}, read as {@link StudyTimeZones#zoneOf} reads it: rows saved
   * before offsets were refused hold names that Postgres would read with the opposite sign.
   */
  public static final String LEARNER_ZONE =
      "CASE WHEN v.time_zone LIKE '%"
          + StudyTimeZones.REGION_SEPARATOR
          + "%' AND v.time_zone NOT LIKE '"
          + StudyTimeZones.SYSTEM_V_PREFIX
          + "%' THEN v.time_zone ELSE '"
          + StudyTimeZones.DEFAULT
          + "' END";

  private StudyDaySql() {}
}

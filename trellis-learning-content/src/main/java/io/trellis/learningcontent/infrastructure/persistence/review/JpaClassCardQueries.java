package io.trellis.learningcontent.infrastructure.persistence.review;

import io.trellis.learningcontent.application.videolesson.port.ClassCardQueries;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaClassCardQueries implements ClassCardQueries {
  // A learner's study day is at most two days behind the UTC date.
  private static final int ZONE_MARGIN_DAYS = 2;

  private final ReviewCardJpaRepository cards;

  @Override
  public Totals totals(
      final long classId,
      final Collection<Long> studentIds,
      final Instant now,
      final Instant activeSince,
      final int retentionDays) {
    final LocalDate oldestStudyDate =
        LocalDate.ofInstant(now, ZoneOffset.UTC).minusDays(retentionDays + ZONE_MARGIN_DAYS);
    final ReviewCardJpaRepository.ClassTotalsRow row =
        cards.classTotals(
            classId,
            studentIds.toArray(Long[]::new),
            now,
            activeSince,
            retentionDays,
            oldestStudyDate);
    return new Totals(
        row.getStudents().intValue(),
        row.getCardsDue().intValue(),
        row.getActiveStudents().intValue(),
        row.getReviewers().intValue(),
        row.getRetention());
  }
}

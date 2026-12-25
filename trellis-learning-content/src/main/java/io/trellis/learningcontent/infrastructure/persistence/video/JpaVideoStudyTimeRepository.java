package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.application.video.port.VideoStudyTimeRepository;
import java.time.Instant;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaVideoStudyTimeRepository implements VideoStudyTimeRepository {
  private final VideoStudyDayJpaRepository days;

  @Override
  public void addWatched(
      final long learnerId, final LocalDate studyDate, final long watchedMs, final Instant now) {
    days.addWatched(learnerId, studyDate, watchedMs, now);
  }

  @Override
  public long watchedMsOn(final long learnerId, final LocalDate studyDate) {
    return days.watchedMsOn(learnerId, studyDate).orElse(0L);
  }
}

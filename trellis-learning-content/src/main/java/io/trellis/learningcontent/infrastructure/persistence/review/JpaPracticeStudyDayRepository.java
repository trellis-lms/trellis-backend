package io.trellis.learningcontent.infrastructure.persistence.review;

import io.trellis.learningcontent.application.review.port.PracticeStudyDayRepository;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaPracticeStudyDayRepository implements PracticeStudyDayRepository {
  private final PracticeStudyDayJpaRepository studyDays;

  @Override
  public void add(final long learnerId, final LocalDate studyDate) {
    studyDays.insertIfAbsent(learnerId, studyDate);
  }
}

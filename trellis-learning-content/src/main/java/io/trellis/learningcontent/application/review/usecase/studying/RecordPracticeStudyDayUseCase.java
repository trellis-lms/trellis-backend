package io.trellis.learningcontent.application.review.usecase.studying;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.application.review.port.PracticeStudyDayRepository;
import io.trellis.learningcontent.application.video.port.VideoLearnerRepository;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Counts the study day of a practice reported by another module: the day the practice happened, in
 * the learner's time zone, however late the report arrives. No permission: only an event reaches
 * it.
 */
@Service
@RequiredArgsConstructor
public class RecordPracticeStudyDayUseCase {
  private final VideoLearnerRepository learners;
  private final PracticeStudyDayRepository studyDays;
  private final Clock clock;

  @Transactional
  @Observed(name = "review.study-day.record")
  public void execute(final RequestContext ctx, final long userId, final Instant practisedAt) {
    final VideoLearner learner =
        learners.findOrCreate(VideoLearner.draft(userId, clock.instant())).withSupportedTimeZone();
    studyDays.add(learner.id(), StudyDay.of(practisedAt, ZoneId.of(learner.timeZone())));
  }
}

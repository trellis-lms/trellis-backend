package io.trellis.learningcontent.application.review.usecase.overview;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.port.DayCounts;
import io.trellis.learningcontent.application.review.port.ReviewLogRepository;
import io.trellis.learningcontent.application.review.port.ReviewQueries;
import io.trellis.learningcontent.application.review.view.TopicView;
import io.trellis.learningcontent.application.review.view.TopicsView;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import io.trellis.learningcontent.domain.review.policy.ReviewLimits;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The learner's words by topic, counted in one query. "Today" is what a session of the topic would
 * ask: the learning cards due, the reviews due within the reviews left, and the new words within
 * the new cards left.
 */
@Service
@RequiredArgsConstructor
public class ListTopicsUseCase {
  private final VideoLearners learners;
  private final ReviewQueries queries;
  private final ReviewLogRepository logs;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "review.topics.list")
  public TopicsView execute(final RequestContext ctx, final String language) {
    final VideoLearner learner = learners.resolve(ctx);
    final Instant now = DatabaseInstants.now(clock);
    final ZoneId zone = ZoneId.of(learner.timeZone());
    final DayCounts done = logs.countsOn(learner.id(), StudyDay.of(now, zone));
    final int reviewsLeft = Math.max(0, ReviewLimits.REVIEWS_PER_DAY - done.reviewsDone());
    final int newLeft = Math.max(0, ReviewLimits.NEW_PER_DAY - done.newDone());

    final List<TopicView> topics = new ArrayList<>();
    int unsorted = 0;
    for (final ReviewQueries.TopicCounts row :
        queries.topicCounts(
            learner.id(),
            language,
            now,
            now.plus(ReviewLimits.LEARN_AHEAD),
            StudyDay.nextStart(now, zone))) {
      if (row.topic() == null) {
        unsorted = row.words();
        continue;
      }
      topics.add(
          new TopicView(
              WordTopic.valueOf(row.topic()),
              row.words(),
              row.known(),
              row.latestAt(),
              row.languages(),
              row.learningDue()
                  + Math.min(row.reviewsDue(), reviewsLeft)
                  + Math.min(row.fresh(), newLeft)));
    }
    topics.sort((a, b) -> a.topic().compareTo(b.topic()));
    return new TopicsView(topics, unsorted);
  }
}

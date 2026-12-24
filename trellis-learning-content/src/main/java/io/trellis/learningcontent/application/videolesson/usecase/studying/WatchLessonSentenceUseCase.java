package io.trellis.learningcontent.application.videolesson.usecase.studying;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.support.LessonWork;
import io.trellis.learningcontent.application.videolesson.view.MyLessonProgressView;
import io.trellis.learningcontent.domain.videolesson.value.LessonStep;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A key sentence was played. */
@Service
@RequiredArgsConstructor
public class WatchLessonSentenceUseCase {
  private final LessonWork work;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "video-assignment.watch")
  public MyLessonProgressView execute(
      final RequestContext ctx, final String id, final int cueIndex) {
    final Instant now = DatabaseInstants.now(clock);
    final LessonWork.Sentence sentence = work.hold(ctx, id, cueIndex, LessonStep.WATCH, now);
    return work.record(sentence, before -> before.watched(now), now);
  }
}

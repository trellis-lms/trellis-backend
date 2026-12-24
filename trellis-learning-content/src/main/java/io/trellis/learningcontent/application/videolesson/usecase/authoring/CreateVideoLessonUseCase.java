package io.trellis.learningcontent.application.videolesson.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.mapper.VideoLessonMapper;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonRepository;
import io.trellis.learningcontent.application.videolesson.support.LessonContentChecks;
import io.trellis.learningcontent.application.videolesson.support.LessonOwners;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonView;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Starts a lesson as a draft. A retry with the same {@code Idempotency-Key} makes no second one.
 */
@Service
@RequiredArgsConstructor
public class CreateVideoLessonUseCase {
  private final VideoLessonRepository lessonRepository;
  private final LessonContentChecks contentChecks;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.MANAGE)
  // The key is scoped to the caller: two users may well pick the same client-generated key.
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Observed(name = "video-lesson.create")
  public VideoLessonView execute(
      final RequestContext ctx, final LessonContent draft, final String idempotencyKey) {
    final Long ownerId = LessonOwners.ownerId(ctx);
    contentChecks.requireDraft(null, draft);

    final VideoLesson created =
        lessonRepository.create(
            VideoLesson.create(ownerId, draft, DatabaseInstants.now(clock)), draft);
    return VideoLessonMapper.toVideoLessonView(created, null, draft);
  }
}

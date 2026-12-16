package io.trellis.learningcontent.application.video.usecase.noting;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.mapper.VideoNoteMapper;
import io.trellis.learningcontent.application.video.port.VideoNoteRepository;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.LibraryVideoIds;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.view.VideoNoteView;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.model.VideoNote;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adds a note to a video. With an {@code Idempotency-Key} a retry returns the stored first result
 * instead of a second note.
 */
@Service
@RequiredArgsConstructor
public class AddVideoNoteUseCase {
  private final VideoNoteRepository notes;
  private final VideoLearners learners;
  private final ValidationPipeline<VideoNoteCommand> validationPipeline;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // The key is scoped to the caller: two users may well pick the same client-generated key.
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Observed(name = "video.note.add")
  public VideoNoteView execute(
      final RequestContext ctx,
      final String videoIdText,
      final VideoNoteCommand command,
      final String idempotencyKey) {
    final YoutubeVideoId videoId = LibraryVideoIds.require(videoIdText);
    validationPipeline.validate(ctx, command);

    final VideoLearner learner = learners.resolve(ctx);
    final VideoNote created =
        notes.create(
            VideoNote.draft(
                learner.id(),
                videoId,
                command.atMs(),
                command.body(),
                DatabaseInstants.now(clock)));

    return VideoNoteMapper.toVideoNoteView(created);
  }
}

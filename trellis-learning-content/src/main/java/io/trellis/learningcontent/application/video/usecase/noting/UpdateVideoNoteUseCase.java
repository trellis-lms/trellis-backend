package io.trellis.learningcontent.application.video.usecase.noting;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.mapper.VideoNoteMapper;
import io.trellis.learningcontent.application.video.port.VideoNoteRepository;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.support.VideoNoteLoader;
import io.trellis.learningcontent.application.video.view.VideoNoteView;
import io.trellis.learningcontent.domain.video.model.VideoNote;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Edits a note the client has read, refusing if it moved underneath them. */
@Service
@RequiredArgsConstructor
public class UpdateVideoNoteUseCase {
  private final VideoNoteRepository notes;
  private final VideoNoteLoader noteLoader;
  private final VideoLearners learners;
  private final ValidationPipeline<VideoNoteCommand> validationPipeline;
  private final Clock clock;

  /**
   * @param expectedVersion the version the client edited (from {@code If-Match}); a different
   *     current version is 412, a concurrent writer between our read and write is 409
   */
  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "video.note.update")
  public VideoNoteView execute(
      final RequestContext ctx,
      final String id,
      final long expectedVersion,
      final VideoNoteCommand command) {
    validationPipeline.validate(ctx, command);

    final VideoNote current = noteLoader.requireOwned(learners.resolve(ctx).id(), id);
    if (current.version() != expectedVersion) {
      throw VideoErrors.noteVersionMismatch(id, current.version(), expectedVersion);
    }

    final VideoNote updated =
        current.edit(command.atMs(), command.body(), DatabaseInstants.now(clock));
    notes.update(updated);

    return VideoNoteMapper.toVideoNoteView(updated);
  }
}

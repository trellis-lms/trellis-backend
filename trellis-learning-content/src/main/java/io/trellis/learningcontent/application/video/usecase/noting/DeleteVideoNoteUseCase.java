package io.trellis.learningcontent.application.video.usecase.noting;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.port.VideoNoteRepository;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.support.VideoNoteLoader;
import io.trellis.learningcontent.domain.video.model.VideoNote;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Deletes one of the caller's notes. */
@Service
@RequiredArgsConstructor
public class DeleteVideoNoteUseCase {
  private final VideoNoteRepository notes;
  private final VideoNoteLoader noteLoader;
  private final VideoLearners learners;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "video.note.delete")
  public void execute(final RequestContext ctx, final String id) {
    final VideoNote note = noteLoader.requireOwned(learners.resolve(ctx).id(), id);

    notes.delete(note.id(), note.learnerId());
  }
}

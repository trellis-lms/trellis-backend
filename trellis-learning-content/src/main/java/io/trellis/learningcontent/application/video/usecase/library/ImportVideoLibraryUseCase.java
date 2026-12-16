package io.trellis.learningcontent.application.video.usecase.library;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.mapper.VideoLibraryMapper;
import io.trellis.learningcontent.application.video.port.VideoLibraryRepository;
import io.trellis.learningcontent.application.video.port.VideoNoteRepository;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.view.LibraryImportView;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.ImportedLibraryVideo;
import io.trellis.learningcontent.domain.video.value.ImportedVideoNote;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Takes in what the browser kept before the library lived on the server, once. Safe to repeat: a
 * video the library already holds is only moved forward in time (never back), and a note the
 * learner already has is not added twice, so a retry after a lost response changes nothing.
 */
@Service
@RequiredArgsConstructor
public class ImportVideoLibraryUseCase {
  private final VideoLibraryRepository library;
  private final VideoNoteRepository notes;
  private final VideoLearners learners;
  private final ValidationPipeline<ImportVideoLibraryCommand> validationPipeline;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "video.library.import")
  public LibraryImportView execute(
      final RequestContext ctx, final ImportVideoLibraryCommand command) {
    validationPipeline.validate(ctx, command);

    final VideoLearner learner = learners.resolve(ctx);
    final Instant now = DatabaseInstants.now(clock);
    final List<ImportedLibraryVideo> videos =
        command.videos().stream()
            .map(video -> VideoLibraryMapper.toImportedLibraryVideo(video, now))
            .toList();
    final List<ImportedVideoNote> imported =
        command.notes().stream()
            .map(note -> VideoLibraryMapper.toImportedVideoNote(note, now))
            .toList();

    final int videosChanged = library.importVideos(learner.id(), videos, now);
    final int notesAdded = notes.importNotes(learner.id(), imported, now);

    return new LibraryImportView(videosChanged, notesAdded);
  }
}

package io.trellis.learningcontent.application.video.usecase.library;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.mapper.VideoLibraryMapper;
import io.trellis.learningcontent.application.video.port.VideoLibraryQueries;
import io.trellis.learningcontent.application.video.port.VideoLibraryRepository;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.support.VideoTranscriptLoader;
import io.trellis.learningcontent.application.video.view.LibraryVideoView;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.model.VideoTranscript;
import io.trellis.learningcontent.domain.video.value.LibraryVideoDetails;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records that the learner opened a video: adds it to their library, or refreshes its details and
 * moves it to the front of the recent list. Naturally idempotent (a retry only moves the
 * timestamp), so it takes no {@code Idempotency-Key}.
 */
@Service
@RequiredArgsConstructor
public class OpenLibraryVideoUseCase {
  private final VideoLibraryRepository library;
  private final VideoLibraryQueries queries;
  private final VideoLearners learners;
  private final VideoTranscriptLoader transcriptLoader;
  private final ValidationPipeline<OpenLibraryVideoCommand> validationPipeline;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "video.library.open")
  public LibraryVideoView execute(final RequestContext ctx, final OpenLibraryVideoCommand command) {
    validationPipeline.validate(ctx, command);

    final VideoLearner learner = learners.resolve(ctx);
    final YoutubeVideoId videoId = new YoutubeVideoId(command.videoId());
    final LibraryVideoDetails details =
        VideoLibraryMapper.toLibraryVideoDetails(command, transcriptIdOf(command, videoId));
    final Instant now = DatabaseInstants.now(clock);

    library.open(learner.id(), details, now);

    return queries
        .find(learner.id(), videoId)
        .orElseThrow(
            () ->
                new IllegalStateException(
                    LearningContentMessages.VIDEO_LIBRARY_ENTRY_VANISHED_AFTER_OPEN));
  }

  /** The library only stores the link, so it must name a real transcript of this very video. */
  private Long transcriptIdOf(final OpenLibraryVideoCommand command, final YoutubeVideoId videoId) {
    if (command.transcriptId() == null) {
      return null;
    }
    final VideoTranscript transcript = transcriptLoader.load(command.transcriptId());
    if (!transcript.videoId().equals(videoId)) {
      throw VideoErrors.transcriptNotFound(command.transcriptId());
    }
    return transcript.id();
  }
}

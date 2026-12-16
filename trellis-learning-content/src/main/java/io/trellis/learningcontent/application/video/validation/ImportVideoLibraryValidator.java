package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.library.ImportVideoLibraryCommand;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import org.springframework.stereotype.Component;

/**
 * Rules of a one-time upload of browser data. The batch is bounded so one request cannot become a
 * bulk load; only the first violations of a hostile body are worth reporting.
 */
@Component
public class ImportVideoLibraryValidator implements CommandValidator<ImportVideoLibraryCommand> {
  public static final int MAX_VIDEOS = 50;
  public static final int MAX_NOTES = 500;

  @Override
  public void validate(
      final RequestContext ctx,
      final ImportVideoLibraryCommand command,
      final Violations violations) {
    violations.check(
        command.videos().size() <= MAX_VIDEOS,
        "videos",
        VideoValidationCodes.TOO_MANY,
        "too many videos");
    violations.check(
        command.notes().size() <= MAX_NOTES,
        "notes",
        VideoValidationCodes.TOO_MANY,
        "too many notes");
    if (command.videos().size() > MAX_VIDEOS || command.notes().size() > MAX_NOTES) {
      return;
    }

    for (int i = 0; i < command.videos().size(); i++) {
      final ImportVideoLibraryCommand.Video video = command.videos().get(i);
      if (video == null) {
        violations.add("videos[" + i + "]", VideoValidationCodes.REQUIRED, "video is required");
        continue;
      }
      LibraryVideoRules.check(
          violations,
          "videos[" + i + "].",
          video.videoId(),
          video.title(),
          video.channelName(),
          video.durationSeconds(),
          video.language());
      violations.check(
          video.lastOpenedAt() != null,
          "videos[" + i + "].lastOpenedAt",
          VideoValidationCodes.REQUIRED,
          "lastOpenedAt is required");
    }
    for (int i = 0; i < command.notes().size(); i++) {
      final ImportVideoLibraryCommand.Note note = command.notes().get(i);
      if (note == null) {
        violations.add("notes[" + i + "]", VideoValidationCodes.REQUIRED, "note is required");
        continue;
      }
      violations.check(
          YoutubeVideoId.isValid(note.videoId()),
          "notes[" + i + "].videoId",
          VideoValidationCodes.INVALID,
          "videoId is invalid");
      VideoNoteValidator.checkNote(violations, "notes[" + i + "].", note.atMs(), note.body());
      violations.check(
          note.createdAt() != null,
          "notes[" + i + "].createdAt",
          VideoValidationCodes.REQUIRED,
          "createdAt is required");
    }
  }
}

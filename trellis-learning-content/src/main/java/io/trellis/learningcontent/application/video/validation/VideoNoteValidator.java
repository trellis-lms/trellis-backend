package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.noting.VideoNoteCommand;
import io.trellis.learningcontent.domain.video.model.VideoNote;
import io.trellis.learningcontent.domain.video.value.VideoLimits;
import org.springframework.stereotype.Component;

/** Rules of a note's content, for a new note and an edit alike. */
@Component
public class VideoNoteValidator implements CommandValidator<VideoNoteCommand> {

  @Override
  public void validate(
      final RequestContext ctx, final VideoNoteCommand command, final Violations violations) {
    checkNote(violations, "", command.atMs(), command.body());
  }

  static void checkNote(
      final Violations violations, final String prefix, final Long atMs, final String body) {
    violations.check(
        atMs != null && atMs >= 0 && atMs <= VideoLimits.MAX_TIMELINE_MS,
        prefix + "atMs",
        VideoValidationCodes.OUT_OF_RANGE,
        "atMs must lie on the video timeline");
    violations.check(
        body != null && !body.isBlank(),
        prefix + "body",
        VideoValidationCodes.REQUIRED,
        "body is required");
    violations.check(
        body == null || body.length() <= VideoNote.MAX_BODY,
        prefix + "body",
        VideoValidationCodes.TOO_LONG,
        "body is too long");
  }
}

package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.port.VideoTranscriptRepository;
import io.trellis.learningcontent.application.video.usecase.requesting.RequestVideoTranscriptCommand;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Rules of a transcript request. The endpoint is anonymous, so these are also what keeps arbitrary
 * input from becoming rows and upstream fetches: only well-formed video ids and a closed list of
 * languages get through.
 */
@Component
@RequiredArgsConstructor
public class RequestVideoTranscriptValidator
    implements CommandValidator<RequestVideoTranscriptCommand> {
  static final String FIELD_VIDEO_ID = "videoId";
  static final String FIELD_LANGUAGE = "language";
  static final String FIELD_TRANSLATE_TO = "translateTo";
  static final String SAME_AS_LANGUAGE = "SAME_AS_LANGUAGE";

  private final VideoTranscriptRepository transcripts;

  @Override
  public void validate(
      final RequestContext ctx,
      final RequestVideoTranscriptCommand command,
      final Violations violations) {
    violations.check(
        YoutubeVideoId.isValid(command.videoId()),
        FIELD_VIDEO_ID,
        VideoValidationCodes.INVALID,
        "videoId must be an 11-character YouTube video id");
    violations.check(
        LanguageCode.isSupported(command.language()) || isHeld(command),
        FIELD_LANGUAGE,
        VideoValidationCodes.UNSUPPORTED,
        "language is not a supported language tag");
    if (command.translateTo() != null) {
      violations.check(
          LanguageCode.isSupported(command.translateTo()),
          FIELD_TRANSLATE_TO,
          VideoValidationCodes.UNSUPPORTED,
          "translateTo is not a supported language tag");
      violations.check(
          !command.translateTo().equals(command.language()),
          FIELD_TRANSLATE_TO,
          SAME_AS_LANGUAGE,
          "translateTo must differ from language");
    }
  }

  // Captions can be in a language nobody can ask a source for; once they are here they open.
  private boolean isHeld(final RequestVideoTranscriptCommand command) {
    return command.translateTo() == null
        && YoutubeVideoId.isValid(command.videoId())
        && LanguageCode.isKept(command.language())
        && transcripts
            .findByRequest(
                new YoutubeVideoId(command.videoId()), new LanguageCode(command.language()), null)
            .isPresent();
  }
}

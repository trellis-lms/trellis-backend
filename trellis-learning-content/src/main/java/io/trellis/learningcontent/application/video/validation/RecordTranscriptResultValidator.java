package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.dto.TranscriptFailureCode;
import io.trellis.learningcontent.api.dto.TranscriptOutcome;
import io.trellis.learningcontent.application.video.usecase.recording.RecordTranscriptResultCommand;
import io.trellis.learningcontent.domain.video.value.CaptionTrack;
import io.trellis.learningcontent.domain.video.value.TranscriptSegment;
import io.trellis.learningcontent.domain.video.value.VideoLimits;
import io.trellis.learningcontent.domain.video.value.VideoMetadata;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Rules of a worker result. The worker is trusted, but its payload is stored verbatim as JSONB and
 * served to every browser, so size and shape are bounded here rather than trusted. Every list is
 * checked in full but reported only up to {@link #MAX_REPORTED} violations, so a hostile body
 * cannot turn the error response into an amplifier.
 */
@Component
public class RecordTranscriptResultValidator
    implements CommandValidator<RecordTranscriptResultCommand> {
  public static final int MAX_SEGMENTS = 10_000;
  public static final int MAX_SEGMENT_TEXT = 1_000;
  public static final long MAX_TOTAL_TEXT = 1_000_000;
  static final int MAX_REPORTED = 20;
  static final int MAX_AVAILABLE_LANGUAGES = 50;
  static final int MAX_LANGUAGE_TAG = 35;
  static final Pattern LANGUAGE_TAG = Pattern.compile("^[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})*$");

  static final String FIELD_OUTCOME = "outcome";
  static final String FIELD_FAILURE_CODE = "failureCode";
  static final String FIELD_TRACK = "track";
  static final String FIELD_VIDEO = "video";
  static final String FIELD_SEGMENTS = "segments";
  static final String FIELD_TRANSLATION = "translation";
  static final String FIELD_AVAILABLE_LANGUAGES = "availableLanguages";

  @Override
  public void validate(
      final RequestContext ctx,
      final RecordTranscriptResultCommand command,
      final Violations violations) {
    if (command.outcome() == null) {
      violations.add(FIELD_OUTCOME, VideoValidationCodes.REQUIRED, "outcome is required");
      return;
    }
    validateVideo(command.video(), violations);
    validateAvailableLanguages(command, violations);
    if (command.outcome() == TranscriptOutcome.READY) {
      validateReady(command, violations);
    } else {
      validateFailed(command, violations);
    }
  }

  private static void validateAvailableLanguages(
      final RecordTranscriptResultCommand command, final Violations violations) {
    final List<String> languages = command.availableLanguages();
    if (languages.isEmpty()) {
      return;
    }
    violations.check(
        command.failureCode() == TranscriptFailureCode.LANGUAGE_UNAVAILABLE,
        FIELD_AVAILABLE_LANGUAGES,
        VideoValidationCodes.NOT_ALLOWED,
        "availableLanguages is only for LANGUAGE_UNAVAILABLE");
    violations.check(
        languages.size() <= MAX_AVAILABLE_LANGUAGES
            && languages.stream()
                .allMatch(
                    language ->
                        language.length() <= MAX_LANGUAGE_TAG
                            && LANGUAGE_TAG.matcher(language).matches()),
        FIELD_AVAILABLE_LANGUAGES,
        VideoValidationCodes.INVALID,
        "availableLanguages must be at most " + MAX_AVAILABLE_LANGUAGES + " language tags");
  }

  private static void validateReady(
      final RecordTranscriptResultCommand command, final Violations violations) {
    violations.check(
        command.failureCode() == null,
        FIELD_FAILURE_CODE,
        VideoValidationCodes.NOT_ALLOWED,
        "failureCode is only for a FAILED outcome");
    validateTrack(command.track(), violations);
    violations.check(
        !command.segments().isEmpty(),
        FIELD_SEGMENTS,
        VideoValidationCodes.REQUIRED,
        "segments must not be empty");
    validateSegments(FIELD_SEGMENTS, command.segments(), violations);
    validateSegments(FIELD_TRANSLATION, command.translation(), violations);
  }

  private static void validateFailed(
      final RecordTranscriptResultCommand command, final Violations violations) {
    violations.check(
        command.failureCode() != null,
        FIELD_FAILURE_CODE,
        VideoValidationCodes.REQUIRED,
        "failureCode is required for a FAILED outcome");
    violations.check(
        command.track() == null,
        FIELD_TRACK,
        VideoValidationCodes.NOT_ALLOWED,
        "track is only for a READY outcome");
    violations.check(
        command.segments().isEmpty() && command.translation().isEmpty(),
        FIELD_SEGMENTS,
        VideoValidationCodes.NOT_ALLOWED,
        "segments and translation are only for a READY outcome");
  }

  private static void validateVideo(final VideoMetadata video, final Violations violations) {
    if (video == null) {
      return;
    }
    violations.check(
        video.title() == null || video.title().length() <= VideoLimits.MAX_TITLE,
        FIELD_VIDEO,
        VideoValidationCodes.TOO_LONG,
        "video.title must be at most " + VideoLimits.MAX_TITLE + " characters");
    violations.check(
        video.channelName() == null || video.channelName().length() <= VideoLimits.MAX_CHANNEL,
        FIELD_VIDEO,
        VideoValidationCodes.TOO_LONG,
        "video.channelName must be at most " + VideoLimits.MAX_CHANNEL + " characters");
    violations.check(
        video.durationSeconds() == null
            || (video.durationSeconds() >= 0
                && video.durationSeconds() <= VideoLimits.MAX_TIMELINE_MS / 1_000),
        FIELD_VIDEO,
        VideoValidationCodes.OUT_OF_RANGE,
        "video.durationSeconds is out of range");
  }

  private static void validateTrack(final CaptionTrack track, final Violations violations) {
    if (track == null || track.kind() == null || track.sourceLanguage() == null) {
      violations.add(
          FIELD_TRACK,
          VideoValidationCodes.REQUIRED,
          "track with kind and sourceLanguage is required");
      return;
    }
    violations.check(
        track.sourceLanguage().length() <= MAX_LANGUAGE_TAG
            && LANGUAGE_TAG.matcher(track.sourceLanguage()).matches(),
        FIELD_TRACK,
        VideoValidationCodes.INVALID,
        "track.sourceLanguage must be a language tag");
  }

  private static void validateSegments(
      final String field, final List<TranscriptSegment> segments, final Violations violations) {
    if (segments.size() > MAX_SEGMENTS) {
      violations.add(
          field,
          VideoValidationCodes.TOO_MANY,
          field + " must have at most " + MAX_SEGMENTS + " items");
      return;
    }
    long totalText = 0;
    long previousStart = 0;
    for (int index = 0; index < segments.size(); index++) {
      final TranscriptSegment segment = segments.get(index);
      final String at = field + "[" + index + "]";
      totalText += segment.text() == null ? 0 : segment.text().length();
      if (violations.asList().size() >= MAX_REPORTED) {
        continue;
      }
      violations.check(
          segment.text() != null
              && !segment.text().isBlank()
              && segment.text().length() <= MAX_SEGMENT_TEXT,
          at + ".text",
          VideoValidationCodes.INVALID,
          "text must be 1 to " + MAX_SEGMENT_TEXT + " characters");
      violations.check(
          segment.startMs() >= 0
              && segment.endMs() > segment.startMs()
              && segment.endMs() <= VideoLimits.MAX_TIMELINE_MS,
          at,
          VideoValidationCodes.INVALID,
          "startMs and endMs must satisfy 0 <= startMs < endMs <= " + VideoLimits.MAX_TIMELINE_MS);
      violations.check(
          segment.startMs() >= previousStart,
          at,
          VideoValidationCodes.OUT_OF_ORDER,
          "segments must be ordered by startMs");
      previousStart = segment.startMs();
    }
    violations.check(
        totalText <= MAX_TOTAL_TEXT,
        field,
        VideoValidationCodes.TOO_LONG,
        field + " must hold at most " + MAX_TOTAL_TEXT + " characters of text in total");
  }
}

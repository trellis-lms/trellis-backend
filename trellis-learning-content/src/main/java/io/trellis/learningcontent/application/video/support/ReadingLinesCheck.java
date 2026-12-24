package io.trellis.learningcontent.application.video.support;

import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import io.trellis.learningcontent.domain.video.value.ReadingLine;
import io.trellis.learningcontent.domain.video.value.ReadingScript;
import io.trellis.learningcontent.domain.video.value.TranscriptSegment;
import java.util.List;
import org.springframework.stereotype.Component;

/** Holds a result of readings against the transcript it is for. */
@Component
public class ReadingLinesCheck {
  private static final String FIELD_LINES = "lines";
  private static final int MAX_REPORTED = 20;

  public void check(
      final List<ReadingLine> lines,
      final List<TranscriptSegment> segments,
      final ReadingScript script) {
    final Violations violations = new Violations();
    violations.check(
        lines.size() == segments.size(),
        FIELD_LINES,
        VideoValidationCodes.MISMATCH,
        "lines must be one for each segment of the transcript");
    violations.throwIfAny();

    for (int index = 0; index < lines.size(); index++) {
      if (violations.asList().size() >= MAX_REPORTED) {
        break;
      }
      final ReadingLine line = lines.get(index);
      final String at = FIELD_LINES + "[" + index + "]";
      violations.check(
          line.spells(segments.get(index).text()),
          at,
          VideoValidationCodes.MISMATCH,
          "the pieces joined must be the segment's text");
      violations.check(
          line.readingsFit(script),
          at,
          VideoValidationCodes.INVALID,
          "readings must be kana for Japanese, pinyin and zhuyin for Chinese");
    }
    violations.throwIfAny();
  }
}

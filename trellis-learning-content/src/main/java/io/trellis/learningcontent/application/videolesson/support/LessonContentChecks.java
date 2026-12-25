package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.review.support.TranscriptRefs;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.policy.LessonContentRules;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Holds content against the rules, the lesson it replaces and the transcript it names. */
@Component
@RequiredArgsConstructor
public class LessonContentChecks {
  private static final String FIELD_VIDEO_ID = "videoId";

  private final TranscriptRefs transcripts;

  /**
   * @param lesson the lesson being edited, or null when it is being created
   */
  public void requireDraft(final VideoLesson lesson, final LessonContent content) {
    final Violations violations = new Violations();
    LessonContentRules.checkDraft(content, violations);
    finish(lesson, content, violations);
  }

  public void requireSave(final VideoLesson lesson, final LessonContent content) {
    final Violations violations = new Violations();
    LessonContentRules.checkSave(content, violations);
    finish(lesson, content, violations);
  }

  private void finish(
      final VideoLesson lesson, final LessonContent content, final Violations violations) {
    violations.check(
        lesson == null || lesson.videoId().equals(content.videoId()),
        FIELD_VIDEO_ID,
        LessonContentRules.MISMATCH,
        "the video of a lesson cannot change");
    violations.throwIfAny();
    transcripts.idOf(content.transcriptId(), content.videoId());
  }
}

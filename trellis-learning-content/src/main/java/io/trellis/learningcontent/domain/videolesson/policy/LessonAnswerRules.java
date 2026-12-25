package io.trellis.learningcontent.domain.videolesson.policy;

import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.api.dto.SelfRating;

/**
 * What a lesson answer must carry before anything is read. Sizes and counts are then checked as for
 * any practice answer.
 */
public final class LessonAnswerRules {
  public static final int MAX_CLIENT_ANSWER_ID = 64;

  private LessonAnswerRules() {}

  public static void check(
      final String clientAnswerId,
      final PracticeExerciseKind kind,
      final SelfRating selfRating,
      final String typed,
      final Violations violations) {
    violations.check(
        clientAnswerId != null
            && !clientAnswerId.isBlank()
            && clientAnswerId.length() <= MAX_CLIENT_ANSWER_ID,
        "clientAnswerId",
        LessonContentRules.REQUIRED,
        "clientAnswerId of up to " + MAX_CLIENT_ANSWER_ID + " characters is required");
    violations.check(
        kind == PracticeExerciseKind.SHADOWING || kind == PracticeExerciseKind.DICTATION,
        "kind",
        LessonContentRules.UNSUPPORTED,
        "kind must be SHADOWING or DICTATION");
    violations.check(
        kind != PracticeExerciseKind.SHADOWING || selfRating != null,
        "selfRating",
        LessonContentRules.REQUIRED,
        "selfRating is required to rate a sentence");
    violations.check(
        kind != PracticeExerciseKind.DICTATION || selfRating == null,
        "selfRating",
        LessonContentRules.INVALID,
        "selfRating is not for a dictation");
    violations.check(
        kind != PracticeExerciseKind.DICTATION || (typed != null && !typed.isBlank()),
        "typed",
        LessonContentRules.REQUIRED,
        "typed is required for a dictation");
  }
}

package io.trellis.learningcontent.application.videolesson.usecase.studying;

import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.api.dto.SelfRating;

/**
 * A try at saying or writing a key sentence.
 *
 * @param clientAnswerId the browser's id of this try, so a resend counts once
 * @param selfRating for {@code SHADOWING} only
 * @param typed for {@code DICTATION} only; the server grades it against the lesson's sentence
 */
public record AnswerLessonSentenceCommand(
    String clientAnswerId, PracticeExerciseKind kind, SelfRating selfRating, String typed) {}

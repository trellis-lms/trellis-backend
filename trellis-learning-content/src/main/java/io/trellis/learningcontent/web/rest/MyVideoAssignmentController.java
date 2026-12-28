package io.trellis.learningcontent.web.rest;

import io.trellis.assessment.api.security.AssessmentFeatureFlags;
import io.trellis.common.aop.FeatureSwitched;
import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoRateLimitPolicies;
import io.trellis.learningcontent.application.videolesson.usecase.studying.AnswerLessonSentenceUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.studying.GetMyVideoAssignmentUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.studying.RemoveLessonWordUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.studying.SaveLessonWordUseCase;
import io.trellis.learningcontent.application.videolesson.usecase.studying.WatchLessonSentenceUseCase;
import io.trellis.learningcontent.application.videolesson.view.LessonAnswerView;
import io.trellis.learningcontent.application.videolesson.view.MyLessonProgressView;
import io.trellis.learningcontent.application.videolesson.view.MyVideoAssignmentView;
import io.trellis.learningcontent.web.rest.dto.videolesson.AnswerLessonSentenceRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The video lessons assigned to the signed-in student. Anybody else's answers 404. */
@RestController
@RequestMapping("/api/me/video-assignments")
@RequiredArgsConstructor
class MyVideoAssignmentController {
  private static final String WORD = "/{id}/words/{wordId}";
  private static final String SENTENCE = "/{id}/sentences/{cueIndex}";

  private final GetMyVideoAssignmentUseCase getMine;
  private final WatchLessonSentenceUseCase watchSentence;
  private final AnswerLessonSentenceUseCase answerSentence;
  private final SaveLessonWordUseCase saveWord;
  private final RemoveLessonWordUseCase removeWord;

  @GetMapping("/{id}")
  public MyVideoAssignmentView getMyVideoAssignment(
      final RequestContext ctx, @PathVariable final String id) {
    return getMine.execute(ctx, id);
  }

  @PutMapping(SENTENCE + "/watched")
  @RateLimited(policy = VideoRateLimitPolicies.ASSIGNMENT_PROGRESS)
  public MyLessonProgressView watchLessonSentence(
      final RequestContext ctx, @PathVariable final String id, @PathVariable final int cueIndex) {
    return watchSentence.execute(ctx, id, cueIndex);
  }

  @PostMapping(SENTENCE + "/answers")
  @RateLimited(policy = VideoRateLimitPolicies.ASSIGNMENT_PROGRESS)
  public LessonAnswerView answerLessonSentence(
      final RequestContext ctx,
      @PathVariable final String id,
      @PathVariable final int cueIndex,
      @Valid @RequestBody final AnswerLessonSentenceRequest request) {
    return answerSentence.execute(ctx, id, cueIndex, request.toCommand());
  }

  @FeatureSwitched(AssessmentFeatureFlags.MY_LEARNING)
  @PutMapping(WORD)
  @RateLimited(policy = VideoRateLimitPolicies.ASSIGNMENT_PROGRESS)
  public MyLessonProgressView saveLessonWord(
      final RequestContext ctx, @PathVariable final String id, @PathVariable final String wordId) {
    return saveWord.execute(ctx, id, wordId);
  }

  @FeatureSwitched(AssessmentFeatureFlags.MY_LEARNING)
  @DeleteMapping(WORD)
  @RateLimited(policy = VideoRateLimitPolicies.ASSIGNMENT_PROGRESS)
  public MyLessonProgressView removeLessonWord(
      final RequestContext ctx, @PathVariable final String id, @PathVariable final String wordId) {
    return removeWord.execute(ctx, id, wordId);
  }
}

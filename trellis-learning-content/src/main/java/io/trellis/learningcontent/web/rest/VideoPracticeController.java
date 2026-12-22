package io.trellis.learningcontent.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.learningcontent.api.security.VideoRateLimitPolicies;
import io.trellis.learningcontent.application.video.usecase.practicing.RecordPracticeAnswerUseCase;
import io.trellis.learningcontent.application.video.view.PracticeAnswerView;
import io.trellis.learningcontent.web.rest.dto.practicing.RecordPracticeAnswerRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Answers to the video practice exercises, recorded for the signed-in learner. An optional {@code
 * Idempotency-Key} makes a retry return the first answer instead of recording a second.
 */
@RestController
@RequestMapping("/api/video-practice/answers")
@RequiredArgsConstructor
class VideoPracticeController {
  private final RecordPracticeAnswerUseCase recordAnswer;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @RateLimited(policy = VideoRateLimitPolicies.PRACTICE_ANSWER)
  public PracticeAnswerView recordAnswer(
      final RequestContext ctx,
      @RequestHeader(name = HttpHeaderNames.IDEMPOTENCY_KEY, required = false)
          final String idempotencyKey,
      @Valid @RequestBody final RecordPracticeAnswerRequest request) {
    return recordAnswer.execute(ctx, request.toCommand(), idempotencyKey);
  }
}

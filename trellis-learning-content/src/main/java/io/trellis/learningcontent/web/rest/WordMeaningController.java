package io.trellis.learningcontent.web.rest;

import io.trellis.common.aop.RateLimited;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoRateLimitPolicies;
import io.trellis.learningcontent.application.wordmeaning.usecase.LookUpWordMeaningUseCase;
import io.trellis.learningcontent.application.wordmeaning.view.WordMeaningView;
import io.trellis.learningcontent.web.rest.dto.wordmeaning.LookUpWordMeaningRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** What a word of a caption means where it stands. A POST so that caption text is in no URL. */
@RestController
@RequestMapping("/api/video-word-meanings")
@RequiredArgsConstructor
class WordMeaningController {
  private final LookUpWordMeaningUseCase lookUp;

  @PostMapping
  @RateLimited(policy = VideoRateLimitPolicies.WORD_MEANING)
  public WordMeaningView lookUp(
      final RequestContext ctx, @Valid @RequestBody final LookUpWordMeaningRequest request) {
    return lookUp.execute(ctx, request.toCommand());
  }
}

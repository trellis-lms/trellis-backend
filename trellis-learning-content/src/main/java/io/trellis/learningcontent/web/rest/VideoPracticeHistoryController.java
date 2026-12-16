package io.trellis.learningcontent.web.rest;

import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.application.video.usecase.history.ListLatestPracticeUseCase;
import io.trellis.learningcontent.application.video.usecase.history.ListPracticeHistoryUseCase;
import io.trellis.learningcontent.application.video.usecase.history.PracticeHistoryRequest;
import io.trellis.learningcontent.application.video.view.LatestPracticeView;
import io.trellis.learningcontent.web.rest.dto.practicing.PracticeHistoryPage;
import io.trellis.learningcontent.web.rest.mapper.PracticeHistoryResponseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The signed-in learner's own practice answers. The learner is always the caller, so another
 * learner's answers are not addressable: they simply are not in the result.
 */
@RestController
@RequestMapping("/api/video-study/me")
@RequiredArgsConstructor
class VideoPracticeHistoryController {
  private final ListPracticeHistoryUseCase listHistory;
  private final ListLatestPracticeUseCase listLatest;

  @GetMapping("/practice")
  public PracticeHistoryPage listHistory(
      final RequestContext ctx,
      @RequestParam(required = false) final String videoId,
      @RequestParam(required = false) final PracticeExerciseKind kind,
      @RequestParam(defaultValue = "" + PracticeHistoryRequest.DEFAULT_FIRST) final int first,
      @RequestParam(required = false) final String after) {
    return PracticeHistoryResponseMapper.toPracticeHistoryPage(
        listHistory.execute(ctx, new PracticeHistoryRequest(videoId, kind, first, after)));
  }

  @GetMapping("/videos/{videoId}/practice/latest")
  public LatestPracticeView listLatest(
      final RequestContext ctx, @PathVariable final String videoId) {
    return listLatest.execute(ctx, videoId);
  }
}

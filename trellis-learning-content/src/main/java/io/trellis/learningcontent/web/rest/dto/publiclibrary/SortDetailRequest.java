package io.trellis.learningcontent.web.rest.dto.publiclibrary;

import io.trellis.learningcontent.domain.video.value.SortDetail;
import io.trellis.learningcontent.domain.video.value.SortScore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** What explains an attempt's outcome, as the worker sends it; see {@link SortDetail}. */
public record SortDetailRequest(
    @Size(max = 3) List<@Valid ScoreRequest> topics,
    @Size(max = 3) List<@Valid ScoreRequest> kinds,
    Double topicMargin,
    Double kindMargin,
    Integer characters,
    Boolean titleOnly,
    @Size(max = 100) @Pattern(regexp = SortDetail.ERROR_CLASS_PATTERN) String errorClass) {

  public record ScoreRequest(@NotNull @Size(max = 32) String value, @NotNull double score) {
    SortScore toScore() {
      return new SortScore(value, score);
    }
  }

  public SortDetail toDetail() {
    return new SortDetail(
        scores(topics), scores(kinds), topicMargin, kindMargin, characters, titleOnly, errorClass);
  }

  private static List<SortScore> scores(final List<ScoreRequest> scores) {
    return scores == null ? null : scores.stream().map(ScoreRequest::toScore).toList();
  }
}

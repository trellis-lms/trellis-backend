package io.trellis.learningcontent.application.video.usecase.history;

import io.trellis.common.page.PageSize;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;

/**
 * @param videoId optional filter, raw as the client sent it
 * @param kind optional filter
 * @param first page size, clamped to {@link #MAX_FIRST}
 * @param after cursor of the previous page, or null for the first page
 */
public record PracticeHistoryRequest(
    String videoId, PracticeExerciseKind kind, int first, String after) {
  public static final int DEFAULT_FIRST = 20;
  public static final int MAX_FIRST = PageSize.MAX;

  public PracticeHistoryRequest {
    videoId = videoId == null || videoId.isBlank() ? null : videoId;
    first = first <= 0 ? DEFAULT_FIRST : Math.min(first, MAX_FIRST);
    after = after == null || after.isBlank() ? null : after;
  }
}

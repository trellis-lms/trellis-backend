package io.trellis.learningcontent.application.videolesson.port;

import io.trellis.common.page.PageSize;
import io.trellis.learningcontent.domain.videolesson.value.LessonSort;
import io.trellis.learningcontent.domain.videolesson.value.LessonStatus;

/**
 * @param query text to find in the title or channel, or null for all
 * @param status null for all
 * @param language null for all
 * @param first page size, clamped to {@link PageSize#MAX}
 * @param after cursor of the previous page, or null for the first page
 */
public record VideoLessonFilter(
    String query, LessonStatus status, String language, LessonSort sort, int first, String after) {
  public static final int DEFAULT_FIRST = 20;

  public VideoLessonFilter {
    sort = sort == null ? LessonSort.UPDATED : sort;
    first = first <= 0 ? DEFAULT_FIRST : Math.min(first, PageSize.MAX);
    after = after == null || after.isBlank() ? null : after;
  }
}

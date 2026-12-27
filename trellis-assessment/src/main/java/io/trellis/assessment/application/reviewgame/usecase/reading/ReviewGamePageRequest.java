package io.trellis.assessment.application.reviewgame.usecase.reading;

import io.trellis.common.page.PageSize;

/**
 * @param page starts at 0; a negative one reads the first
 * @param size clamped to {@link PageSize#MAX}
 */
public record ReviewGamePageRequest(int page, int size) {
  public static final int DEFAULT_SIZE = 10;

  public ReviewGamePageRequest {
    page = Math.max(page, 0);
    size = size <= 0 ? DEFAULT_SIZE : Math.min(size, PageSize.MAX);
  }

  long offset() {
    return (long) page * size;
  }
}

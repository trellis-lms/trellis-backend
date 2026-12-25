package io.trellis.learningcontent.application.video.usecase.publiclibrary;

import io.trellis.common.page.PageSize;

/**
 * @param page starts at 0; a negative one reads the first
 * @param size clamped to {@link PageSize#MAX}
 */
public record PublicVideoPageRequest(int page, int size) {
  public static final int DEFAULT_SIZE = 20;

  public PublicVideoPageRequest {
    page = Math.max(page, 0);
    size = size <= 0 ? DEFAULT_SIZE : Math.min(size, PageSize.MAX);
  }
}

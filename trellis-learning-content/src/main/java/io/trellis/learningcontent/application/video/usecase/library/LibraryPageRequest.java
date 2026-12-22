package io.trellis.learningcontent.application.video.usecase.library;

import io.trellis.common.page.PageSize;

/**
 * @param first page size, clamped to {@link #MAX_FIRST}
 * @param after cursor of the previous page, or null for the first page
 */
public record LibraryPageRequest(int first, String after) {
  public static final int DEFAULT_FIRST = 20;
  public static final int MAX_FIRST = PageSize.MAX;

  public LibraryPageRequest {
    first = first <= 0 ? DEFAULT_FIRST : Math.min(first, MAX_FIRST);
    after = after == null || after.isBlank() ? null : after;
  }
}

package io.trellis.assessment.application.questionset.usecase.reading;

import io.trellis.common.page.PageSize;

/**
 * @param page starts at 0; a negative one reads the first
 * @param size clamped to {@link PageSize#MAX}
 */
public record ListSharedQuestionSetsQuery(int page, int size, String search, String subject) {
  public static final int DEFAULT_SIZE = 20;

  public ListSharedQuestionSetsQuery {
    page = Math.max(page, 0);
    size = size <= 0 ? DEFAULT_SIZE : Math.min(size, PageSize.MAX);
    search = search == null || search.isBlank() ? null : search.strip();
    subject = subject == null || subject.isBlank() ? null : subject.strip();
  }
}

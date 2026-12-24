package io.trellis.classroom.application.classpost.usecase.reading;

import io.trellis.classroom.api.dto.ClassPostState;

/**
 * @param state null for every post
 */
public record ClassPostsQuery(ClassPostState state, int first, String after) {
  public static final int DEFAULT_FIRST = 20;
  public static final int MAX_FIRST = 100;

  public ClassPostsQuery {
    first = Math.clamp(first, 1, MAX_FIRST);
  }
}

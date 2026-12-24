package io.trellis.classroom.application.classpost.validation;

import java.util.List;
import java.util.Objects;

/** One post to write on each of several classes; a class named twice gets one post. */
public record NewPosts(List<String> classIds, PostDetails details, boolean publish) {
  public NewPosts {
    classIds =
        classIds == null
            ? List.of()
            : classIds.stream().map(id -> Objects.toString(id, "")).distinct().toList();
  }
}

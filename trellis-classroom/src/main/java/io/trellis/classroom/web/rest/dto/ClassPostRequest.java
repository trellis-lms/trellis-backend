package io.trellis.classroom.web.rest.dto;

import io.trellis.classroom.application.classpost.validation.PostDetails;
import jakarta.validation.constraints.NotNull;

public record ClassPostRequest(@NotNull String title, @NotNull String body) {
  public PostDetails toDetails() {
    return new PostDetails(title, body);
  }
}

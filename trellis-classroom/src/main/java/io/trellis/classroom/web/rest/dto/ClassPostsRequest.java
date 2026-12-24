package io.trellis.classroom.web.rest.dto;

import io.trellis.classroom.application.classpost.validation.NewPosts;
import io.trellis.classroom.application.classpost.validation.PostDetails;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ClassPostsRequest(
    @NotNull List<String> classIds,
    @NotNull String title,
    @NotNull String body,
    @NotNull Boolean publish) {
  public NewPosts toNewPosts() {
    return new NewPosts(classIds, new PostDetails(title, body), publish);
  }
}

package io.trellis.classroom.application.classpost.validation;

/** Title and body of a post; blank edges are cut, the text between them is kept as typed. */
public record PostDetails(String title, String body) {
  public PostDetails {
    title = title == null ? "" : title.strip();
    body = body == null ? "" : body.strip();
  }
}

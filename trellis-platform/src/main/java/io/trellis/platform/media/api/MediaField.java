package io.trellis.platform.media.api;

/**
 * Where in its owner a picture sits. Access can depend on it: a picture in an explanation or an
 * answer must not reach a student before the result is released.
 */
public enum MediaField {
  PROMPT,
  CHOICE,
  EXPLANATION,
  ANSWER
}

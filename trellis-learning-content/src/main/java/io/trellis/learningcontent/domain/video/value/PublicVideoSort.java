package io.trellis.learningcontent.domain.video.value;

/** The orders the public list can be read in; each one ends in the video's id, so it is stable. */
public enum PublicVideoSort {
  /** Kept by the most learners first. */
  POPULAR,
  /** Listed last first. */
  NEWEST,
  /** Shortest first; a video of unknown length comes last. */
  SHORTEST
}

package io.trellis.learningcontent.domain.video.value;

/** One answer the classifier weighed, and how close it came. */
public record SortScore(String value, double score) {}

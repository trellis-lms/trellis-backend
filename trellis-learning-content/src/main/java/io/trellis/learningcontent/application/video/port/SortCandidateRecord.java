package io.trellis.learningcontent.application.video.port;

/** A video whose sort request has just been claimed by this transaction. */
public record SortCandidateRecord(
    String videoId,
    long transcriptId,
    String title,
    String channelName,
    Integer durationSeconds,
    boolean availabilityKnown) {}

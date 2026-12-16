package io.trellis.learningcontent.application.video.usecase.library;

/** A video the learner opened, as the player knows it; the learner is always the caller. */
public record OpenLibraryVideoCommand(
    String videoId,
    String title,
    String channelName,
    Integer durationSeconds,
    String language,
    String transcriptId) {}

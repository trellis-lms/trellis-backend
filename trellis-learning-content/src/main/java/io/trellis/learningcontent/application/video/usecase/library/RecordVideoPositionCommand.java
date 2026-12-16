package io.trellis.learningcontent.application.video.usecase.library;

/** Where the learner is in the video, in milliseconds from its start. */
public record RecordVideoPositionCommand(Long positionMs) {}

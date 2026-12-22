package io.trellis.learningcontent.application.video.usecase.noting;

/** The editable content of a note: where on the video timeline it sits, and what it says. */
public record VideoNoteCommand(Long atMs, String body) {}

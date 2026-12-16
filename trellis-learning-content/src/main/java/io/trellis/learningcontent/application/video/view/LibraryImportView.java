package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;

/** What an import changed: videos added or moved forward in time, and notes added. */
public record LibraryImportView(@NotNull int videosChanged, @NotNull int notesAdded) {}

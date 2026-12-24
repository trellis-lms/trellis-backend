package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One student of an assignment, sentence by sentence. */
public record AssignmentStudentView(
    @NotNull RosterStudentView student,
    @NotNull int savedWordCount,
    @NotNull List<SentenceProgressView> sentences) {}

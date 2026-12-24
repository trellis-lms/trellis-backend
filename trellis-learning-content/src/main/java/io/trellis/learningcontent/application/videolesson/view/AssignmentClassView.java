package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;

public record AssignmentClassView(
    @NotNull String id, @NotNull String name, @NotNull boolean archived) {}

package io.trellis.classroom.web.rest.dto;

import jakarta.validation.constraints.NotNull;

/** The code as the student typed it: case, spaces and dashes do not matter. */
public record InviteAcceptRequest(@NotNull String code) {}

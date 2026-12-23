package io.trellis.classroom.web.rest.dto;

import io.trellis.classroom.application.teachingclass.validation.ClassDetails;
import jakarta.validation.constraints.NotNull;

public record ClassRequest(@NotNull String name, String description) {
  public ClassDetails toDetails() {
    return new ClassDetails(name, description);
  }
}

package io.trellis.assessment.api.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/** The value of a node attribute: a string, a number, a boolean or a list of column widths. */
public record RichValue(@JsonValue Object value) {
  @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
  public RichValue {}
}

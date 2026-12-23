package io.trellis.classroom.application.teachingclass.validation;

/**
 * Name and description a teacher gives a class; blank edges are cut, a blank description is none.
 */
public record ClassDetails(String name, String description) {
  public ClassDetails {
    name = name == null ? "" : name.strip();
    description = description == null || description.isBlank() ? null : description.strip();
  }
}

package io.trellis.classroom.application.teachingclass.view;

/** Active members and usable codes of one class. */
public record ClassCounts(long students, long openInvites) {
  public static final ClassCounts NONE = new ClassCounts(0, 0);
}

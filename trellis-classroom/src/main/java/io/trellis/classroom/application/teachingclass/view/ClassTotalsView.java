package io.trellis.classroom.application.teachingclass.view;

/**
 * Figures over every class of the teacher that is not archived.
 *
 * @param students distinct students: one person in two classes counts once
 */
public record ClassTotalsView(long activeClasses, long students, long openInvites) {}

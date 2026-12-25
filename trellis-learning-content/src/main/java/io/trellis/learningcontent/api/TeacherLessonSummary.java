package io.trellis.learningcontent.api;

import java.util.List;

/**
 * @param running lessons with an assignment that is not yet due
 * @param overdueStudents students past a due date, over the running lessons
 * @param lessons the running lessons with most students overdue, then the one due first
 */
public record TeacherLessonSummary(long running, long overdueStudents, List<HomeLesson> lessons) {}

package io.trellis.learningcontent.api;

/** The video lesson figures of a teacher's home, in a fixed number of queries. */
public interface TeacherLessonHome {
  /** Over the teacher's own lessons only. */
  TeacherLessonSummary summaryOf(Long ownerId, int limit);
}

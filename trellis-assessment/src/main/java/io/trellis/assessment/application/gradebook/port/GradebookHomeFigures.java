package io.trellis.assessment.application.gradebook.port;

import java.util.Map;

/**
 * What the rows of a teacher's gradebook add up to, by round and by the class of the student.
 *
 * @param rounds by round id
 * @param toMarkByClass by class id, classes with nothing to mark left out
 */
public record GradebookHomeFigures(Map<Long, Round> rounds, Map<Long, Long> toMarkByClass) {
  /**
   * @param averageShare the mean of score over maximum of the fully marked papers, null without one
   */
  public record Round(int submitted, int toMark, int ready, Double averageShare) {
    public static final Round NONE = new Round(0, 0, 0, null);
  }
}

package io.trellis.assessment.api.security;

import io.trellis.assessment.AssessmentModule;
import io.trellis.common.security.PermissionCatalog;

/**
 * Permissions of the Assessment module, seeded to {@code instructor} by {@code
 * schema/assessment/002-question-permissions.sql} and {@code 005-exam-round-permissions.sql};
 * {@link #ATTEMPT_TAKE} to {@code learner} by {@code 007-exam-attempt-permissions.sql}. Holding one
 * is not enough to reach a bank, question, exam or round: only its owner may, or for {@link
 * #ASSIGNMENT_READ} a student the work was given to. {@link #PRACTICE_SET_USE} is held by {@code
 * learner} ({@code 018-practice-set-permissions.sql}) and reaches only the caller's own sets.
 */
@PermissionCatalog(module = AssessmentModule.NAME)
public final class AssessmentPermissions {
  /** Read the banks, questions and exams the caller owns. */
  public static final String QUESTION_SET_READ = "question-set:read";

  /** Create and change the banks, questions and exams the caller owns. */
  public static final String QUESTION_SET_MANAGE = "question-set:manage";

  /**
   * Read an exam someone shared with the caller or assigned to their class, never its answer key.
   * Held by {@code instructor} and {@code learner} ({@code 020-question-set-view-permissions.sql}).
   */
  public static final String QUESTION_SET_VIEW = "question-set:view";

  /** Read the exam rounds the caller gave. */
  public static final String EXAM_ROUND_READ = "exam-round:read";

  /** Give exams to the caller's classes and control those rounds. */
  public static final String EXAM_ROUND_MANAGE = "exam-round:manage";

  /** Read the work given to the caller as a student. */
  public static final String ASSIGNMENT_READ = "assignment:read";

  /** Start, answer and hand in the exams given to the caller. */
  public static final String ATTEMPT_TAKE = "attempt:take";

  /** Move any running exam attempt to another device, for administrators. */
  public static final String ATTEMPT_RECOVER = "exam-attempt:recover";

  /**
   * See device conflicts and open exam locks of every round, for administrators. A teacher sees
   * those of their own rounds under {@link #EXAM_ROUND_MANAGE}.
   */
  public static final String EXAM_DEVICE_READ = "exam-device:read";

  /** Read the live challenges the caller ran. */
  public static final String LIVE_CHALLENGE_READ = "live-challenge:read";

  /** Run live challenges for the caller's classes. */
  public static final String LIVE_CHALLENGE_MANAGE = "live-challenge:manage";

  /** Play the live challenges of the classes the caller is in. */
  public static final String LIVE_CHALLENGE_PLAY = "live-challenge:play";

  /** Write and practise one's own private question sets; never anyone else's. */
  public static final String PRACTICE_SET_USE = "practice-set:use";

  /** A student's own mistakes notebook. */
  public static final String MISTAKE_USE = "mistake:use";

  /** Replay one's own released exam papers as games. */
  public static final String REVIEW_GAME_USE = "review-game:use";

  private AssessmentPermissions() {}
}

package io.trellis.assessment.infrastructure.persistence.erasure;

import io.trellis.assessment.infrastructure.persistence.attempt.ExamAttemptEntity;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Native SQL over the rows an account erasure touches (ADR 0004). */
public interface AssessmentErasureRepository extends Repository<ExamAttemptEntity, Long> {

  @Query(
      nativeQuery = true,
      value =
          """
          SELECT EXISTS (SELECT 1 FROM question_bank WHERE owner_id = :userId)
              OR EXISTS (SELECT 1 FROM question WHERE owner_id = :userId)
              OR EXISTS (SELECT 1 FROM question_set WHERE owner_id = :userId)
              OR EXISTS (SELECT 1 FROM question_set_share WHERE user_id = :userId)
              OR EXISTS (SELECT 1 FROM exam_round WHERE owner_id = :userId)
              OR EXISTS (SELECT 1 FROM exam_round_student WHERE student_id = :userId)
              OR EXISTS (SELECT 1 FROM exam_round_participant WHERE student_id = :userId)
              OR EXISTS (SELECT 1 FROM exam_attempt WHERE student_id = :userId)
              OR EXISTS (SELECT 1 FROM live_challenge WHERE owner_id = :userId)
              OR EXISTS (SELECT 1 FROM live_challenge_player WHERE student_id = :userId)
              OR EXISTS (SELECT 1 FROM mistake_item WHERE learner_id = :userId)
              OR EXISTS (SELECT 1 FROM mistake_paper WHERE learner_id = :userId)
              OR EXISTS (SELECT 1 FROM review_game_best WHERE learner_id = :userId)
              OR EXISTS (SELECT 1 FROM review_game_run WHERE learner_id = :userId)
              OR EXISTS (SELECT 1 FROM self_study_set WHERE learner_id = :userId)
              OR EXISTS (SELECT 1 FROM self_study_run WHERE learner_id = :userId)
              OR EXISTS (SELECT 1 FROM self_study_mock WHERE learner_id = :userId)
          """)
  boolean holdsData(long userId);

  @Query(
      nativeQuery = true,
      value =
          """
          SELECT id FROM exam_attempt WHERE student_id = :userId ORDER BY id
          """)
  List<Long> attemptIds(long userId);

  @Query(
      nativeQuery = true,
      value =
          """
          SELECT id FROM self_study_set WHERE learner_id = :userId ORDER BY id
          """)
  List<Long> practiceSetIds(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE exam_attempt_answer SET response = jsonb_set(response, '{text}', to_jsonb(CAST(:erased AS text)))
           WHERE attempt_id IN (SELECT id FROM exam_attempt WHERE student_id = :userId)
             AND response->>'text' <> '' AND response->>'text' <> :erased
          """)
  void eraseTypedAnswers(long userId, String erased);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE exam_grade_item SET feedback = NULL
           WHERE feedback IS NOT NULL
             AND grade_id IN (SELECT id FROM exam_grade WHERE attempt_id IN (SELECT id FROM exam_attempt WHERE student_id = :userId))
          """)
  void eraseFeedback(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE exam_grade SET reason = :erased
           WHERE attempt_id IN (SELECT id FROM exam_attempt WHERE student_id = :userId) AND reason <> :erased
          """)
  void eraseGradeReasons(long userId, String erased);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE exam_attempt_event SET client_address = NULL, user_agent = NULL
           WHERE attempt_id IN (SELECT id FROM exam_attempt WHERE student_id = :userId)
             AND (client_address IS NOT NULL OR user_agent IS NOT NULL)
          """)
  void clearAttemptAddresses(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE exam_attempt_binding SET device_hash = NULL, session_id = NULL, updated_at = :now
           WHERE attempt_id IN (SELECT id FROM exam_attempt WHERE student_id = :userId)
             AND (device_hash IS NOT NULL OR session_id IS NOT NULL)
          """)
  void clearAttemptDevices(long userId, Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM exam_device_lock WHERE student_id = :userId
          """)
  void deleteDeviceLocks(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE exam_device_event
             SET device_hash = NULL, session_id = NULL,
                 reason = CASE WHEN reason IS NULL THEN NULL ELSE :erased END
           WHERE student_id = :userId
          """)
  void eraseDeviceEvents(long userId, String erased);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE exam_round_participant SET alias = NULL WHERE student_id = :userId AND alias IS NOT NULL
          """)
  void clearAliases(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE exam_round_event SET reason = :erased WHERE student_id = :userId AND reason <> :erased
          """)
  void eraseRoundEventReasons(long userId, String erased);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM exam_round_student t
           WHERE t.student_id = :userId
             AND EXISTS (SELECT 1 FROM exam_round r
                          WHERE r.id = t.round_id AND r.state IN ('DRAFT', 'SCHEDULED', 'OPEN'))
             AND NOT EXISTS (SELECT 1 FROM exam_round_participant p
                              WHERE p.round_id = t.round_id AND p.student_id = t.student_id)
          """)
  void removeUnstartedSeats(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM mistake_event WHERE learner_id = :userId
          """)
  void deleteMistakeEvents(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM mistake_item WHERE learner_id = :userId
          """)
  void deleteMistakeItems(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM review_game_best WHERE learner_id = :userId
          """)
  void deleteGameBests(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM review_game_run WHERE learner_id = :userId
          """)
  void deleteGameRuns(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM self_study_mock WHERE learner_id = :userId
          """)
  void deleteMocks(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM self_study_run_choice
           WHERE run_id IN (SELECT id FROM self_study_run WHERE learner_id = :userId)
          """)
  void deleteRunChoices(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM self_study_run_answer
           WHERE run_id IN (SELECT id FROM self_study_run WHERE learner_id = :userId)
          """)
  void deleteRunAnswers(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM self_study_run WHERE learner_id = :userId
          """)
  void deleteRuns(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM self_study_set WHERE learner_id = :userId
          """)
  void deletePracticeSets(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM question_set_share WHERE user_id = :userId
          """)
  void deleteReceivedShares(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM live_challenge_ticket WHERE person_id = :userId
          """)
  void deleteChallengeTickets(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE exam_round
             SET closes_at = :now, due_at = least(due_at, :now), version = version + 1, updated_at = :now
           WHERE owner_id = :userId AND state = 'OPEN' AND (closes_at IS NULL OR closes_at > :now)
          """)
  void closeOpenRounds(long userId, Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE exam_round SET state = 'CANCELLED', version = version + 1, updated_at = :now
           WHERE owner_id = :userId AND state = 'SCHEDULED'
          """)
  void cancelScheduledRounds(long userId, Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE exam_round_link SET enabled = FALSE, retired_at = :now
           WHERE retired_at IS NULL
             AND round_id IN (SELECT id FROM exam_round WHERE owner_id = :userId)
          """)
  void retireExamLinks(long userId, Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE live_challenge
             SET phase = 'CANCELLED', finished_at = :now, epoch = epoch + 1, paused = FALSE
           WHERE owner_id = :userId AND phase NOT IN ('FINISHED', 'CANCELLED')
          """)
  void cancelLiveChallenges(long userId, Instant now);
}

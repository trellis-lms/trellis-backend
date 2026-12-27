package io.trellis.assessment.application.round.view;

import io.trellis.assessment.api.dto.HandInKind;
import io.trellis.assessment.api.dto.PaperStatus;
import io.trellis.assessment.api.dto.RoundParticipantStatus;
import io.trellis.assessment.api.dto.RoundSeatEntry;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * @param studentId the student in the seat; exactly one of it and {@code guestId} is set
 * @param guestId the guest in the seat, a person without an account
 * @param name the account's display name, or what the guest typed
 * @param email what the guest typed, or null; null for a student
 * @param detailsClearedAt when the guest's name and email were cleared, or null; the name is then
 *     empty
 * @param startedAt when the first attempt started, or null; tells apart seats with one name
 * @param entry which way the person came to the seat
 * @param classIds the round's classes the student is an active member of; empty for one who left
 * @param reachable still has access to the round; false after being removed from every class.
 *     Always true in a round for its link alone
 * @param attemptId the latest handed-in paper, which a release names; null before one
 * @param openAttemptId the paper a row opens: the latest while it waits for marking, else the one
 *     that counts; null before a hand-in
 * @param runningAttemptId the paper being written right now, which a device recovery names; null
 *     when none is
 * @param handedInAt when the latest handed-in paper was handed in, or null
 * @param handInKind who or what handed that paper in, or null
 * @param late that paper was handed in after the due date
 * @param paperStatus where that paper stands, or null before it has a grade
 * @param score its current score, the marked questions only while some wait; null as above
 * @param maxScore what it could have scored; null as above
 * @param gradeNumber its current grade, which a release names; null as above
 * @param releasedAt when it was last released, or null
 * @param voidedAt when the student's papers were voided, or null; a voided paper has no status,
 *     score or grade here
 */
public record RoundParticipantView(
    String studentId,
    String guestId,
    @NotNull String name,
    String email,
    Instant detailsClearedAt,
    String alias,
    @NotNull RoundParticipantStatus status,
    @NotNull RoundSeatEntry entry,
    @NotNull List<String> classIds,
    boolean reachable,
    Instant startedAt,
    Instant handedInAt,
    HandInKind handInKind,
    boolean late,
    PaperStatus paperStatus,
    BigDecimal score,
    BigDecimal maxScore,
    String attemptId,
    String openAttemptId,
    Integer gradeNumber,
    Instant releasedAt,
    Instant voidedAt,
    String runningAttemptId) {}

package io.trellis.assessment.application.grading.view;

import io.trellis.assessment.api.dto.HandInKind;
import io.trellis.assessment.api.dto.PaperStatus;
import io.trellis.assessment.api.dto.RoundSeatEntry;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * A handed-in paper as the round's teacher reads it, with the current grade.
 *
 * @param studentId whose paper it is; exactly one of it and {@code guestId} is set
 * @param guestId the guest whose paper it is, a person without an account
 * @param email what the guest typed, or null; null for a student
 * @param detailsClearedAt when the guest's name and email were cleared, or null; the name is then
 *     empty
 * @param entry which way the person came to the seat
 * @param number which attempt of the student this is
 * @param networkAddress masked; null once it is cleared
 * @param device what the student's browser said it is; null as above
 * @param gradeNumber the current grade, to send back with a change; null before the paper is marked
 * @param pendingCount the questions still waiting for a score
 * @param releasedScore the score the student was last given, or null before the first release
 * @param restricted the student is barred from the round for now
 * @param voidedAt when the student's papers in the round were voided, or null
 * @param papers every handed-in paper of the student in the round, this one included, oldest first
 * @param previousAttemptId the paper of the student before this one in name order, or null
 * @param nextAttemptId the paper of the student after this one, or null
 */
public record PaperView(
    @NotNull String attemptId,
    @NotNull String roundId,
    @NotNull String roundName,
    @NotNull String title,
    String studentId,
    String guestId,
    @NotNull String name,
    String email,
    Instant detailsClearedAt,
    @NotNull RoundSeatEntry entry,
    String alias,
    int number,
    @NotNull Instant startedAt,
    @NotNull Instant handedInAt,
    @NotNull HandInKind handInKind,
    boolean late,
    int leaveCount,
    @NotNull List<PaperLeaveView> leaves,
    String networkAddress,
    String device,
    Integer gradeNumber,
    BigDecimal score,
    BigDecimal maxScore,
    int pendingCount,
    PaperStatus paperStatus,
    Instant releasedAt,
    BigDecimal releasedScore,
    boolean restricted,
    Instant voidedAt,
    @NotNull List<PaperSectionView> sections,
    @NotNull List<PaperRefView> papers,
    String previousAttemptId,
    String nextAttemptId) {}

package io.trellis.assessment.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.trellis.assessment.api.dto.AssignmentKind;
import io.trellis.assessment.api.dto.AssignmentStatus;
import io.trellis.assessment.api.dto.HandInKind;
import io.trellis.assessment.api.dto.ResultStatus;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * One line of a student's to-do list.
 *
 * @param title the exam's title or the video's channel, the second line under the name
 * @param classId one of the student's classes that got it; null for chosen students
 * @param publishedAt when it opened
 * @param closesAt the planned closing time
 * @param closedAt when it actually stopped taking work, or null while it still may
 * @param restricted the teacher has barred this student from it, or voided their papers
 * @param attemptsUsed how many attempts the student has made
 * @param runningAttemptId the attempt to resume, or null
 * @param canStart open, an attempt left, time left and not barred
 * @param lastHandedInAt when the latest handed-in paper was handed in, or null
 * @param lastHandInKind who or what handed that paper in, or null
 * @param late that paper was handed in after the due date
 * @param lastHandedInAttemptId that paper, whose result can be read; null when there is none
 * @param score the score of the released paper that counts, absent unless a released score is open
 * @param maxScore what it could have scored, absent with the score
 * @param resultStatus released when any part of any paper's result is open, the score or not;
 *     absent before a hand-in
 * @param resultAttemptId the paper {@code score} belongs to, or else the latest released one;
 *     absent while nothing is released
 */
public record AssignmentItem(
    @NotNull AssignmentKind kind,
    @NotNull String id,
    @NotNull String name,
    @NotNull String title,
    String classId,
    String className,
    Instant opensAt,
    Instant publishedAt,
    Instant closesAt,
    Instant closedAt,
    Instant dueAt,
    @NotNull AssignmentStatus status,
    boolean restricted,
    int attemptsUsed,
    String runningAttemptId,
    boolean canStart,
    Instant lastHandedInAt,
    HandInKind lastHandInKind,
    boolean late,
    String lastHandedInAttemptId,
    @JsonInclude(JsonInclude.Include.NON_NULL) BigDecimal score,
    @JsonInclude(JsonInclude.Include.NON_NULL) BigDecimal maxScore,
    @JsonInclude(JsonInclude.Include.NON_NULL) ResultStatus resultStatus,
    @JsonInclude(JsonInclude.Include.NON_NULL) String resultAttemptId) {}

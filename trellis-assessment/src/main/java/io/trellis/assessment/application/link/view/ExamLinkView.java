package io.trellis.assessment.application.link.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.dto.ExamLinkState;
import io.trellis.assessment.api.dto.ExamLinkViewer;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * What a person reads behind a link before taking the exam: no question, and nothing about who else
 * takes it.
 *
 * @param roundId only for the owner and a seated viewer
 * @param title the name the teacher gave the round
 * @param opensAt null for a draft and when no opening time is set
 * @param closesAt as above, for the closing time
 * @param durationMinutes null without a time limit
 * @param maxAttempts null when attempts are not limited
 * @param requireFullScreen as in {@code ExamAssignmentDetail}, like the two below: the rules a
 *     person is told before starting
 * @param leaveLimit null without a limit
 * @param releaseAtHandIn a result, or part of it, can open without the teacher releasing it
 * @param assignment a seated viewer's own line, with their attempts; absent when the round's state
 *     hides it from their assignments
 * @param guestName the name a seated guest typed; left out for everyone else
 */
public record ExamLinkView(
    @NotNull ExamLinkState state,
    @NotNull ExamLinkViewer viewer,
    String roundId,
    @NotNull String title,
    @NotNull String teacherName,
    Instant opensAt,
    Instant closesAt,
    Integer durationMinutes,
    Integer maxAttempts,
    int questionCount,
    boolean requireFullScreen,
    Integer leaveLimit,
    boolean releaseAtHandIn,
    AssignmentItem assignment,
    @JsonInclude(JsonInclude.Include.NON_NULL) String guestName) {}

package io.trellis.assessment.application.grading.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.trellis.assessment.api.dto.HandInKind;
import io.trellis.assessment.api.dto.ResultStatus;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * A handed-in paper as its student may read it now. A part that is shut is left out of the JSON.
 *
 * @param name the round's name
 * @param title the exam's title
 * @param number which attempt of the student this is
 * @param late handed in after the due date
 * @param status released when any part of a release is open
 * @param sections the questions in the order the student saw them; absent while nothing is open.
 *     Present with a waiting status while the teacher still marks: own answers and marks only
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AttemptResultView(
    @NotNull String attemptId,
    @NotNull String roundId,
    @NotNull String name,
    @NotNull String title,
    int number,
    @NotNull Instant handedInAt,
    @NotNull HandInKind handInKind,
    boolean late,
    int answeredCount,
    @NotNull ResultStatus status,
    BigDecimal score,
    BigDecimal maxScore,
    List<ResultSectionView> sections) {}

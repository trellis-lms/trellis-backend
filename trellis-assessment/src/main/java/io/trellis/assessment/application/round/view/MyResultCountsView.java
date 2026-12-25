package io.trellis.assessment.application.round.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;

/**
 * The totals above the student's results.
 *
 * @param handedIn every exam on the list
 * @param waiting those with nothing released yet
 * @param averageShare the mean of score over maximum of the released scores, from 0 to 1; absent
 *     without one
 */
public record MyResultCountsView(
    @NotNull long handedIn,
    @NotNull long waiting,
    @JsonInclude(JsonInclude.Include.NON_NULL) Double averageShare) {}

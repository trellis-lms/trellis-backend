package io.trellis.app.platform.dto.home;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.trellis.assessment.api.HomeResult;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param handedIn exams with a handed-in paper
 * @param waiting those with nothing released yet
 * @param averageShare the mean of score over maximum of the released scores, from 0 to 1
 * @param items the latest hand-ins
 */
public record LearnerResultsBlock(
    long handedIn,
    long waiting,
    @JsonInclude(JsonInclude.Include.NON_NULL) Double averageShare,
    @NotNull List<HomeResult> items) {}

package io.trellis.assessment.application.selfstudy.view;

import io.trellis.assessment.domain.selfstudy.model.MockMark;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * @param answer the accepted text of a fill-in question or the model answer of an essay
 */
public record PracticeCheckView(
    @NotNull MockMark mark, @NotNull List<String> correctChoiceIds, String answer) {}

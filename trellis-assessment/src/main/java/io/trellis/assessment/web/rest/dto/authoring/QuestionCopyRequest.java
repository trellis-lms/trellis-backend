package io.trellis.assessment.web.rest.dto.authoring;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * @param questionRevisionIds revisions held by the latest revision of the source exam
 */
public record QuestionCopyRequest(
    @NotBlank String sourceQuestionSetId,
    @NotEmpty @Size(max = 500) List<@NotNull String> questionRevisionIds) {}

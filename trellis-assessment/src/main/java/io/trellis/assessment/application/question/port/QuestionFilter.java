package io.trellis.assessment.application.question.port;

import io.trellis.assessment.api.dto.QuestionDifficulty;
import io.trellis.assessment.api.dto.QuestionType;

/** What the question picker narrows by; a null part does not narrow. */
public record QuestionFilter(
    Long bankId,
    String text,
    QuestionType type,
    QuestionDifficulty difficulty,
    String subject,
    String topic) {}

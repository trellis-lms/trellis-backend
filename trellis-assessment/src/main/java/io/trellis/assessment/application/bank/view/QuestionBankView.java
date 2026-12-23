package io.trellis.assessment.application.bank.view;

import jakarta.validation.constraints.NotNull;

public record QuestionBankView(
    @NotNull String id,
    @NotNull String name,
    String subject,
    boolean isDefault,
    boolean archived,
    long version,
    long questionCount) {}

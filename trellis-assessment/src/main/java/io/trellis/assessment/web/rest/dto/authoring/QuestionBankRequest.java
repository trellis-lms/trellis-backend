package io.trellis.assessment.web.rest.dto.authoring;

import io.trellis.assessment.application.bank.validation.BankDetails;
import jakarta.validation.constraints.NotNull;

public record QuestionBankRequest(@NotNull String name, String subject) {
  public BankDetails toDetails() {
    return new BankDetails(name, subject);
  }
}

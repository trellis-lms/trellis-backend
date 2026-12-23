package io.trellis.assessment.application.bank.validation;

public record BankDetails(String name, String subject) {
  public BankDetails {
    name = name == null ? "" : name.strip();
    subject = subject == null || subject.isBlank() ? null : subject.strip();
  }
}

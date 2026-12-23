package io.trellis.assessment.application.bank.mapper;

import io.trellis.assessment.application.bank.view.QuestionBankView;
import io.trellis.assessment.domain.bank.model.QuestionBank;

public final class QuestionBankMapper {
  private QuestionBankMapper() {}

  public static QuestionBankView toQuestionBankView(
      final QuestionBank bank, final long questionCount) {
    return new QuestionBankView(
        bank.id().toString(),
        bank.name(),
        bank.subject(),
        bank.isDefault(),
        bank.isArchived(),
        bank.version(),
        questionCount);
  }
}

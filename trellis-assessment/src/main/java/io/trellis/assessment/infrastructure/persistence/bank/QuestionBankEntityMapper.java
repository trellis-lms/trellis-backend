package io.trellis.assessment.infrastructure.persistence.bank;

import io.trellis.assessment.domain.bank.model.QuestionBank;

final class QuestionBankEntityMapper {
  private QuestionBankEntityMapper() {}

  static QuestionBank toDomain(final QuestionBankEntity entity) {
    return new QuestionBank(
        entity.getId(),
        entity.getOwnerId(),
        entity.getName(),
        entity.getSubject(),
        entity.isDefaultBank(),
        entity.getArchivedAt(),
        entity.getVersion(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }
}

package io.trellis.assessment.infrastructure.persistence.bank;

import io.trellis.assessment.application.bank.port.QuestionBankRepository;
import io.trellis.assessment.domain.bank.model.QuestionBank;
import io.trellis.platform.persistence.jdbc.JdbcSupport;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaQuestionBankRepository implements QuestionBankRepository {
  private final QuestionBankJpaRepository banks;

  @Override
  public Optional<QuestionBank> findById(final Long id) {
    return banks.findById(id).map(QuestionBankEntityMapper::toDomain);
  }

  @Override
  public List<QuestionBank> findAllOwnedBy(final Long ownerId) {
    return banks.findAllOwnedBy(ownerId).stream().map(QuestionBankEntityMapper::toDomain).toList();
  }

  @Override
  public Optional<QuestionBank> findFallback(final Long ownerId) {
    return banks.findFallback(ownerId).map(QuestionBankEntityMapper::toDomain);
  }

  @Override
  public QuestionBank create(
      final Long ownerId, final String name, final String subject, final Instant now) {
    final QuestionBankEntity entity = new QuestionBankEntity();
    entity.setOwnerId(ownerId);
    entity.setName(name);
    entity.setSubject(subject);
    entity.setDefaultBank(false);
    entity.setVersion(QuestionBank.FIRST_VERSION);
    entity.setCreatedAt(now);
    entity.setUpdatedAt(now);
    return QuestionBankEntityMapper.toDomain(banks.save(entity));
  }

  @Override
  public void createDefaultIfAbsent(final Long ownerId, final String name, final Instant now) {
    banks.insertDefaultIfAbsent(ownerId, name, now);
  }

  @Override
  public void update(final QuestionBank next) {
    final int rows =
        banks.updateIfVersionMatches(
            next.id(),
            next.name(),
            next.subject(),
            next.archivedAt(),
            next.version(),
            next.updatedAt());
    JdbcSupport.requireUpdated(rows, QuestionBank.AGGREGATE_TYPE, next.id());
  }

  @Override
  public Map<Long, Long> countQuestionsByBank(final Long ownerId) {
    return banks.countQuestionsByBank(ownerId).stream()
        .collect(
            Collectors.toMap(
                QuestionBankJpaRepository.BankQuestionCount::getBankId,
                QuestionBankJpaRepository.BankQuestionCount::getQuestionCount));
  }
}

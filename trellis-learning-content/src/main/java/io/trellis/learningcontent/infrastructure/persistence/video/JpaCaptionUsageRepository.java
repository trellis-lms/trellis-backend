package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.api.dto.CaptionCallOutcome;
import io.trellis.learningcontent.api.dto.CaptionSource;
import io.trellis.learningcontent.application.video.port.CaptionAccountUsageRecord;
import io.trellis.learningcontent.application.video.port.CaptionReservationRecord;
import io.trellis.learningcontent.application.video.port.CaptionSourceTotalsRecord;
import io.trellis.learningcontent.application.video.port.CaptionUsageRecord;
import io.trellis.learningcontent.application.video.port.CaptionUsageRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaCaptionUsageRepository implements CaptionUsageRepository {
  private final CaptionSourceUsageJpaRepository usage;
  private final CaptionSourceReservationJpaRepository reservations;

  @Override
  public boolean insert(final CaptionReservationRecord reservation) {
    return reservations.add(
            reservation.key(),
            reservation.source().name(),
            reservation.day(),
            reservation.costMicros(),
            reservation.createdAt())
        == 1;
  }

  @Override
  public Optional<CaptionReservationRecord> lock(final String key) {
    return reservations.lockByKey(key).map(CaptionSourceEntityMapper::toCaptionReservationRecord);
  }

  @Override
  public boolean charge(final CaptionSource source, final LocalDate day, final long costMicros) {
    usage.openDay(source.name(), day);
    return usage.charge(source.name(), day, costMicros) == 1;
  }

  @Override
  public void delete(final String key) {
    reservations.deleteByKey(key);
  }

  @Override
  public void settle(
      final String key,
      final CaptionCallOutcome outcome,
      final long costMicros,
      final long durationMs) {
    reservations.settle(key, outcome.name(), costMicros, durationMs);
  }

  @Override
  public void correct(
      final CaptionSource source,
      final LocalDate day,
      final long costDifference,
      final boolean succeeded) {
    usage.correct(source.name(), day, costDifference, succeeded ? 1 : 0);
  }

  @Override
  public List<CaptionUsageRecord> between(final LocalDate from, final LocalDate to) {
    return usage.findBetween(from, to).stream()
        .map(CaptionSourceEntityMapper::toCaptionUsageRecord)
        .toList();
  }

  @Override
  public List<CaptionSourceTotalsRecord> totals(
      final LocalDate from, final LocalDate recentFrom, final LocalDate to) {
    return usage.sumPerSource(from, recentFrom, to).stream()
        .map(CaptionSourceEntityMapper::toCaptionSourceTotalsRecord)
        .toList();
  }

  @Override
  public List<CaptionAccountUsageRecord> perAccount(final LocalDate from, final LocalDate to) {
    final List<CaptionSource> paid =
        Arrays.stream(CaptionSource.values())
            .filter(source -> source.provider().isPresent())
            .toList();
    final String sources = paid.stream().map(Enum::name).collect(Collectors.joining(","));
    final String providers =
        paid.stream()
            .map(source -> source.provider().orElseThrow().name())
            .collect(Collectors.joining(","));

    return usage.sumPerAccount(sources, providers, from, to).stream()
        .map(CaptionSourceEntityMapper::toCaptionAccountUsageRecord)
        .toList();
  }

  @Override
  public int purge(final Instant before, final int limit) {
    return reservations.purge(before, limit);
  }
}

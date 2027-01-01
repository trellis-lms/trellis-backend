package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.CaptionCallOutcome;
import io.trellis.learningcontent.api.dto.CaptionSource;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CaptionUsageRepository {
  /** False when the key is already reserved; a concurrent insert of the same key waits. */
  boolean insert(CaptionReservationRecord reservation);

  /** Locks the reservation until the transaction ends. */
  Optional<CaptionReservationRecord> lock(String key);

  /**
   * Adds one call and its cost to the source's day, only while the source is on and both stay
   * within its caps. Concurrent charges of one day queue on the row.
   *
   * @return false when nothing was added
   */
  boolean charge(CaptionSource source, LocalDate day, long costMicros);

  void delete(String key);

  void settle(String key, CaptionCallOutcome outcome, long costMicros, long durationMs);

  /**
   * Corrects a day's cost by the difference to what was reserved and counts the call as settled,
   * and as a success when it was one.
   */
  void correct(CaptionSource source, LocalDate day, long costDifference, boolean succeeded);

  List<CaptionUsageRecord> between(LocalDate from, LocalDate to);

  /**
   * Each source's sums from {@code from} to {@code to} and from {@code recentFrom} to {@code to};
   * only sources with a call since {@code from} are listed.
   */
  List<CaptionSourceTotalsRecord> totals(LocalDate from, LocalDate recentFrom, LocalDate to);

  /** The usage of each paying account per day; only days with a call are listed. */
  List<CaptionAccountUsageRecord> perAccount(LocalDate from, LocalDate to);

  /**
   * Returns how many reservations made before {@code before} were deleted, at most {@code limit}.
   */
  int purge(Instant before, int limit);
}

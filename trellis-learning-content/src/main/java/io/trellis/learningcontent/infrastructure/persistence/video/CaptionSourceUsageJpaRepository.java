package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code caption_source_usage} (ADR 0004). */
public interface CaptionSourceUsageJpaRepository
    extends JpaRepository<CaptionSourceUsageEntity, Long> {

  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO caption_source_usage (source, usage_day, calls, settled, successes, cost_micros)
          VALUES (:source, :day, 0, 0, 0, 0)
          ON CONFLICT ON CONSTRAINT uq_caption_source_usage DO NOTHING
          """,
      nativeQuery = true)
  void openDay(@Param("source") String source, @Param("day") LocalDate day);

  // The caps are read in the statement that adds, so two workers cannot both take the last cent:
  // the second waits on the usage row and then re-checks it.
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE caption_source_usage u
             SET calls = u.calls + 1,
                 cost_micros = u.cost_micros + :cost
            FROM caption_source_setting s
           WHERE u.source = :source
             AND u.usage_day = :day
             AND s.source = u.source
             AND s.enabled
             AND (s.daily_call_cap IS NULL OR u.calls < s.daily_call_cap)
             AND (s.daily_cost_cap_micros IS NULL
                  OR u.cost_micros + :cost <= s.daily_cost_cap_micros)
          """,
      nativeQuery = true)
  int charge(@Param("source") String source, @Param("day") LocalDate day, @Param("cost") long cost);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE caption_source_usage
             SET cost_micros = cost_micros + :difference,
                 settled = settled + 1,
                 successes = successes + :successes
           WHERE source = :source
             AND usage_day = :day
          """,
      nativeQuery = true)
  int correct(
      @Param("source") String source,
      @Param("day") LocalDate day,
      @Param("difference") long difference,
      @Param("successes") int successes);

  @Query(
      value =
          """
          SELECT u.* FROM caption_source_usage u
           WHERE u.usage_day BETWEEN :from AND :to
          """,
      nativeQuery = true)
  List<CaptionSourceUsageEntity> findBetween(
      @Param("from") LocalDate from, @Param("to") LocalDate to);

  interface SourceTotals {
    String getSource();

    int getRecentCalls();

    int getRecentSuccesses();

    long getRecentCostMicros();

    int getCalls();

    int getSuccesses();

    long getCostMicros();
  }

  @Query(
      value =
          """
          SELECT u.source AS "source",
                 CAST(COALESCE(SUM(u.calls) FILTER (WHERE u.usage_day >= :recentFrom), 0)
                      AS integer) AS "recentCalls",
                 CAST(COALESCE(SUM(u.successes) FILTER (WHERE u.usage_day >= :recentFrom), 0)
                      AS integer) AS "recentSuccesses",
                 CAST(COALESCE(SUM(u.cost_micros) FILTER (WHERE u.usage_day >= :recentFrom), 0)
                      AS bigint) AS "recentCostMicros",
                 CAST(SUM(u.calls) AS integer) AS "calls",
                 CAST(SUM(u.successes) AS integer) AS "successes",
                 CAST(SUM(u.cost_micros) AS bigint) AS "costMicros"
            FROM caption_source_usage u
           WHERE u.usage_day BETWEEN :from AND :to
           GROUP BY u.source
          """,
      nativeQuery = true)
  List<SourceTotals> sumPerSource(
      @Param("from") LocalDate from,
      @Param("recentFrom") LocalDate recentFrom,
      @Param("to") LocalDate to);

  interface AccountDay {
    String getProvider();

    LocalDate getUsageDay();

    int getCalls();

    int getSettled();

    int getSuccesses();

    long getCostMicros();
  }

  // Which account pays for a source is the enum's knowledge, so it is passed in as two lists.
  @Query(
      value =
          """
          SELECT a.provider AS "provider",
                 u.usage_day AS "usageDay",
                 CAST(SUM(u.calls) AS integer) AS "calls",
                 CAST(SUM(u.settled) AS integer) AS "settled",
                 CAST(SUM(u.successes) AS integer) AS "successes",
                 CAST(SUM(u.cost_micros) AS bigint) AS "costMicros"
            FROM caption_source_usage u
            JOIN unnest(string_to_array(:sources, ','), string_to_array(:providers, ','))
                 AS a(source, provider) ON a.source = u.source
           WHERE u.usage_day BETWEEN :from AND :to
           GROUP BY a.provider, u.usage_day
          """,
      nativeQuery = true)
  List<AccountDay> sumPerAccount(
      @Param("sources") String sources,
      @Param("providers") String providers,
      @Param("from") LocalDate from,
      @Param("to") LocalDate to);
}

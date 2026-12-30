package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import java.time.LocalDate;
import java.util.List;

/** What translation used on each UTC day: jobs per person and in all, tokens per provider. */
public interface TranslationUsageRepository {
  /**
   * Counts one more queued job for the person, only while it stays within the policy's daily
   * number. Concurrent counts of one person queue on the row.
   *
   * @return false when nothing was added
   */
  boolean chargePerson(long userId, LocalDate day);

  /** The same for the whole platform's daily number. */
  boolean chargePlatform(LocalDate day);

  int platformRequests(LocalDate day);

  void addTokens(TranslationAiProvider provider, LocalDate day, long input, long output);

  List<TranslationTokenRecord> tokens(LocalDate day);
}

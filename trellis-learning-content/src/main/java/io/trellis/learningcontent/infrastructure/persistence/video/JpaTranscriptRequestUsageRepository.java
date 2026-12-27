package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.application.video.port.TranscriptRequestUsageRepository;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaTranscriptRequestUsageRepository implements TranscriptRequestUsageRepository {
  private final TranscriptRequestUsageJpaRepository usage;

  @Override
  public boolean charge(final long userId, final LocalDate day) {
    usage.openDay(userId, day);
    return usage.charge(userId, day) == 1;
  }
}

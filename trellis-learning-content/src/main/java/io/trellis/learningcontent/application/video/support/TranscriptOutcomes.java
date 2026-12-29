package io.trellis.learningcontent.application.video.support;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.learningcontent.api.dto.TranscriptFailureCode;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Counts how transcript requests end. Every series exists from the start: a counter that appears
 * with its first failure would hide that failure from an alert on its increase.
 */
@Component
public class TranscriptOutcomes {
  static final String METRIC = "video.transcript.results";
  private static final String FAILURE_TAG = "failure";
  private static final String NONE = "NONE";

  private final Counter ready;
  private final Map<TranscriptFailureCode, Counter> failed =
      new EnumMap<>(TranscriptFailureCode.class);

  TranscriptOutcomes(final MeterRegistry meters) {
    this.ready = meters.counter(METRIC, FAILURE_TAG, NONE);
    for (final TranscriptFailureCode code : TranscriptFailureCode.values()) {
      failed.put(code, meters.counter(METRIC, FAILURE_TAG, code.name()));
    }
  }

  public void ready() {
    ready.increment();
  }

  public void failed(final TranscriptFailureCode code) {
    failed.get(code).increment();
  }
}

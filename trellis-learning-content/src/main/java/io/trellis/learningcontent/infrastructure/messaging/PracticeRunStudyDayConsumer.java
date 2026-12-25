package io.trellis.learningcontent.infrastructure.messaging;

import io.trellis.assessment.api.event.PracticeRunRecordedV1;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import io.trellis.learningcontent.application.review.usecase.studying.RecordPracticeStudyDayUseCase;
import io.trellis.platform.events.consumer.EventHandler;
import io.trellis.platform.events.consumer.InboundEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Consumer of {@code assessment.practice-run.recorded}: practising an own question set keeps the
 * study streak.
 */
@Component
@RequiredArgsConstructor
class PracticeRunStudyDayConsumer implements EventHandler<PracticeRunRecordedV1> {
  /** Inbox-guard key and Kafka group suffix; renaming it delivers the whole topic again. */
  static final String CONSUMER_NAME = "learning-content-practice-study-day";

  private final RecordPracticeStudyDayUseCase recordStudyDay;

  @Override
  public String consumerName() {
    return CONSUMER_NAME;
  }

  @Override
  public String eventType() {
    return PracticeRunRecordedV1.EVENT_TYPE;
  }

  @Override
  public Class<PracticeRunRecordedV1> payloadType() {
    return PracticeRunRecordedV1.class;
  }

  @Override
  public void handle(final RequestContext ctx, final InboundEvent<PracticeRunRecordedV1> event) {
    recordStudyDay.execute(
        ctx, EntityIds.parse(event.payload().learnerId()), event.payload().practisedAt());
  }
}

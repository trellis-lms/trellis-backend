package io.trellis.notification.infrastructure.messaging;

import io.trellis.common.context.RequestContext;
import io.trellis.notification.api.event.InboxDeliveryRequestedV1;
import io.trellis.notification.application.inbox.mapper.InboxDeliveryMapper;
import io.trellis.notification.application.inbox.usecase.delivery.DeliverInboxItemsUseCase;
import io.trellis.platform.events.consumer.EventHandler;
import io.trellis.platform.events.consumer.InboundEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Consumer of {@code notification.inbox-delivery.requested}. The dispatcher runs {@link #handle} in
 * a transaction that also inserts the inbox-guard row, so a redelivered event adds nothing.
 */
@Component
@RequiredArgsConstructor
class InboxDeliveryConsumer implements EventHandler<InboxDeliveryRequestedV1> {
  /** Inbox-guard key and Kafka group suffix; renaming it delivers the whole topic again. */
  static final String CONSUMER_NAME = "notification-inbox-delivery";

  private final DeliverInboxItemsUseCase deliverInboxItems;

  @Override
  public String consumerName() {
    return CONSUMER_NAME;
  }

  @Override
  public String eventType() {
    return InboxDeliveryRequestedV1.EVENT_TYPE;
  }

  @Override
  public Class<InboxDeliveryRequestedV1> payloadType() {
    return InboxDeliveryRequestedV1.class;
  }

  @Override
  public void handle(final RequestContext ctx, final InboundEvent<InboxDeliveryRequestedV1> event) {
    deliverInboxItems.execute(ctx, InboxDeliveryMapper.toInboxDelivery(event.payload()));
  }
}

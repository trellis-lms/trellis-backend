package io.trellis.notification.application.inbox.support;

import io.trellis.notification.api.InboxItems;
import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
import io.trellis.notification.application.inbox.port.InboxItemRepository;
import io.trellis.notification.application.inbox.port.InboxSignals;
import java.time.Clock;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class InboxItemsDone implements InboxItems {
  private final InboxItemRepository inboxItemRepository;
  private final InboxSignals inboxSignals;
  private final Clock clock;

  @Override
  public void renameByKeys(
      final InboxItemKind kind, final Collection<String> dedupeKeys, final String subject) {
    inboxItemRepository.renameByKeys(kind, dedupeKeys, subject);
  }

  @Override
  public void renameByTargets(
      final InboxItemKind kind,
      final InboxTargetType targetType,
      final Collection<Long> targetIds,
      final String subject) {
    inboxItemRepository.renameByTargets(kind, targetType, targetIds, subject);
  }

  @Override
  public void markRead(
      final Long ownerId,
      final InboxItemKind kind,
      final InboxTargetType targetType,
      final Long targetId) {
    if (inboxItemRepository.markReadAbout(ownerId, kind, targetType, targetId, clock.instant())
        > 0) {
      inboxSignals.publish(List.of(ownerId));
    }
  }
}

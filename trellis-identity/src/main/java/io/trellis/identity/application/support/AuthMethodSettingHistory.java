package io.trellis.identity.application.support;

import io.trellis.common.id.EntityIds;
import io.trellis.identity.api.UserDisplayNames;
import io.trellis.identity.application.mapper.AuthMethodSettingsMapper;
import io.trellis.identity.application.port.AuthMethodSettingHistoryRecord;
import io.trellis.identity.application.port.AuthMethodSettingsQueries;
import io.trellis.identity.application.view.AuthMethodSettingHistoryView;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The newest sign-in method revisions, with the names of the people who made them. */
@Component
@RequiredArgsConstructor
public class AuthMethodSettingHistory {
  private static final int LIMIT = 50;

  private final AuthMethodSettingsQueries queries;
  private final UserDisplayNames names;

  public List<AuthMethodSettingHistoryView> recent() {
    final List<AuthMethodSettingHistoryRecord> records = queries.recentHistory(LIMIT);
    final Map<Long, String> people =
        names.namesOf(
            records.stream()
                .flatMap(record -> userId(record.changedBy()).stream())
                .collect(Collectors.toSet()));

    return records.stream()
        .map(
            record ->
                AuthMethodSettingsMapper.toAuthMethodSettingHistoryView(
                    record, userId(record.changedBy()).map(people::get).orElse(null)))
        .toList();
  }

  /** The platform default was written by the system, which has no account. */
  private static Optional<Long> userId(final String actorId) {
    try {
      return Optional.of(EntityIds.parse(actorId));
    } catch (final IllegalArgumentException notAnAccount) {
      return Optional.empty();
    }
  }
}

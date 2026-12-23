package io.trellis.identity.api;

import java.util.Collection;
import java.util.Map;

/** The names of accounts, so another module can show who did something without showing an id. */
public interface UserDisplayNames {
  /** Ids with no account are absent from the result. */
  Map<Long, String> namesOf(Collection<Long> userIds);
}

package io.trellis.identity.api;

import java.util.Collection;
import java.util.Map;

/**
 * How to name and reach accounts. An email address is personal data, so a caller asks only for
 * people its own user already answers for, such as a teacher's students.
 */
public interface UserContacts {
  /** Ids with no account are absent from the result. */
  Map<Long, UserContact> contactsOf(Collection<Long> userIds);
}

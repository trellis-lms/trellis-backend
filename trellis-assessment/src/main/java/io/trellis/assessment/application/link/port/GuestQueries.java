package io.trellis.assessment.application.link.port;

import io.trellis.assessment.application.link.view.GuestContact;
import java.util.Collection;
import java.util.Map;

/** Reads of the people who sit rounds without an account. */
public interface GuestQueries {
  /** By guest id; a guest whose details are cleared is left out. */
  Map<Long, GuestContact> contactsOf(Collection<Long> guestIds);
}

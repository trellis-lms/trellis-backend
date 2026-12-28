package io.trellis.identity.application.port;

import io.trellis.identity.application.view.AuthMethodSettingsCurrentView;
import java.util.List;

/** Read side of the sign-in method settings: returns read models, no domain types. */
public interface AuthMethodSettingsQueries {

  AuthMethodSettingsCurrentView current();

  List<AuthMethodSettingHistoryRecord> recentHistory(int limit);
}

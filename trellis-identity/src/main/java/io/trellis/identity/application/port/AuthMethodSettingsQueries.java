package io.trellis.identity.application.port;

import io.trellis.identity.application.view.AuthMethodSettingHistoryView;
import io.trellis.identity.application.view.AuthMethodSettingsCurrentView;
import java.util.List;

/** Read side of the sign-in method settings: returns views directly, no domain types. */
public interface AuthMethodSettingsQueries {

  AuthMethodSettingsCurrentView current();

  List<AuthMethodSettingHistoryView> recentHistory(int limit);
}

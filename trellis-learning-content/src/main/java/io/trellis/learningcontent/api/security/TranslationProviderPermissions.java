package io.trellis.learningcontent.api.security;

import io.trellis.common.security.PermissionCatalog;
import io.trellis.learningcontent.LearningContentModule;

/**
 * Permissions of the translation providers, seeded by {@code
 * db/changelog/schema/learning-content/037-translation-provider.sql}. No role holds both {@link
 * #MANAGE_KEYS} and {@link #READ_KEYS}: a person can replace a key but never read it.
 */
@PermissionCatalog(module = LearningContentModule.NAME)
public final class TranslationProviderPermissions {
  /** Order the providers, turn them on and off, choose models and limit translations. */
  public static final String MANAGE = "translation-provider:manage";

  /** Save, test or remove a provider's key. */
  public static final String MANAGE_KEYS = "translation-provider-key:manage";

  /** Read the keys back and report what was used; the workers only. */
  public static final String READ_KEYS = "translation-provider-key:read";

  private TranslationProviderPermissions() {}
}

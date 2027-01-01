package io.trellis.identity.application.view;

/** Why an administrator cannot delete an account; all but {@code LAST_ADMIN} also stop an edit. */
public enum AccountProtection {
  SERVICE,
  RECOVERY,
  DELETED,
  LAST_ADMIN
}

package io.trellis.common.security;

/** Permissions of platform operations. */
@PermissionCatalog(module = PlatformPermissions.MODULE)
public final class PlatformPermissions {
  static final String MODULE = "platform";

  /** Re-publish dead-lettered events. */
  public static final String EVENTS_REPLAY = "platform.events:replay";

  /** Rebuild a read model from the source of truth. */
  public static final String READ_MODEL_REBUILD = "platform.read-models:rebuild";

  /** Search the append-only audit trail. */
  public static final String AUDIT_READ = "platform.audit:read";

  /** Download the audit trail. */
  public static final String AUDIT_EXPORT = "platform.audit:export";

  /** Turn platform maintenance mode on or off; holders keep full access while it is on. */
  public static final String MAINTENANCE_MANAGE = "platform.maintenance:manage";

  /** Edit the site's verification tags and search defaults. */
  public static final String SEO_MANAGE = "platform.seo:manage";

  /** Create, list and revoke stored role grants. */
  public static final String ROLE_GRANTS_MANAGE = "platform.role-grants:manage";

  private PlatformPermissions() {}
}

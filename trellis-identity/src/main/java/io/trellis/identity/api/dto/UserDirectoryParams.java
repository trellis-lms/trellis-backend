package io.trellis.identity.api.dto;

/** Query-parameter names of the administrator's user list, which are also its field errors. */
public final class UserDirectoryParams {
  public static final String SEARCH = "q";
  public static final String STATUS = "status";
  public static final String TYPE = "type";
  public static final String ROLE = "role";
  public static final String CREATED_FROM = "createdFrom";
  public static final String CREATED_TO = "createdTo";
  public static final String LAST_SIGN_IN_FROM = "lastSignInFrom";
  public static final String LAST_SIGN_IN_TO = "lastSignInTo";
  public static final String NEVER_SIGNED_IN = "neverSignedIn";

  private UserDirectoryParams() {}
}

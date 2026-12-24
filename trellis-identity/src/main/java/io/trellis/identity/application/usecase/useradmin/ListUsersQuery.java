package io.trellis.identity.application.usecase.useradmin;

/**
 * The filters of the administrator's user list as the client sent them; null or blank means not
 * filtered.
 */
public record ListUsersQuery(
    String q,
    String status,
    String type,
    String role,
    String createdFrom,
    String createdTo,
    String lastSignInFrom,
    String lastSignInTo,
    String neverSignedIn) {}

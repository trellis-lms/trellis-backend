package io.trellis.identity.api;

/**
 * @param name the account's display name
 * @param email the account's address, or null when it has none
 */
public record UserContact(String name, String email) {}

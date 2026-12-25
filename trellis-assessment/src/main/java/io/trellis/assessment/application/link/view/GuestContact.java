package io.trellis.assessment.application.link.view;

/**
 * What a guest typed about themselves.
 *
 * @param email null when they gave none
 */
public record GuestContact(String name, String email) {}

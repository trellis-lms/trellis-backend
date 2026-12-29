package io.trellis.identity.application.usecase.feedback;

/** The filters of the feedback list as the client sent them; null or blank means not filtered. */
public record ListFeedbackQuery(String q, String kind, String state) {}

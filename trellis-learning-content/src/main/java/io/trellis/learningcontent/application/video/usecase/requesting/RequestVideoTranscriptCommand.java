package io.trellis.learningcontent.application.video.usecase.requesting;

/**
 * Raw request values: the validator, not the type, decides whether they are acceptable.
 *
 * @param translateTo null when no translation is wanted
 * @param preferHostedCaptions the requester cannot hear the video itself. The admin's order of
 *     caption sources applies to every device; only a worker run from its local file still uses
 *     this hint
 */
public record RequestVideoTranscriptCommand(
    String videoId, String language, String translateTo, boolean preferHostedCaptions) {}

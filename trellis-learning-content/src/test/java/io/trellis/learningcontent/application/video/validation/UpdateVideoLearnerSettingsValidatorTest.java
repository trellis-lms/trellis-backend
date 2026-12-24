package io.trellis.learningcontent.application.video.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.identifying.UpdateVideoLearnerSettingsCommand;
import lombok.val;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class UpdateVideoLearnerSettingsValidatorTest {
  private final UpdateVideoLearnerSettingsValidator validator =
      new UpdateVideoLearnerSettingsValidator();

  @ParameterizedTest
  @ValueSource(
      strings = {
        "Asia/Ho_Chi_Minh",
        "Asia/Saigon",
        "Europe/Berlin",
        "America/Argentina/Buenos_Aires",
        "Etc/GMT+7",
        "UTC"
      })
  void aRegionZoneIsAccepted(final String zone) {
    // When
    val violations = validate(zone);

    // Then
    assertTrue(violations.isEmpty());
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        " ",
        "+07:00",
        "-03:00",
        "Z",
        "GMT+7",
        "UTC+07:00",
        "UT+7",
        "GMT0",
        "CET",
        "EST",
        "SystemV/EST5",
        "asia/ho_chi_minh",
        "Mars/Olympus_Mons"
      })
  void anythingSqlCouldReadDifferentlyIsRefused(final String zone) {
    // When
    val violations = validate(zone);

    // Then
    assertEquals(1, violations.asList().size());
    assertEquals("timeZone", violations.asList().getFirst().field());
    assertEquals(VideoValidationCodes.INVALID, violations.asList().getFirst().code());
  }

  private Violations validate(final String zone) {
    val violations = new Violations();
    validator.validate(null, new UpdateVideoLearnerSettingsCommand(zone), violations);
    return violations;
  }
}

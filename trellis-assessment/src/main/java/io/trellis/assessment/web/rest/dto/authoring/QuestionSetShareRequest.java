package io.trellis.assessment.web.rest.dto.authoring;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QuestionSetShareRequest(@NotBlank @Email @Size(max = 254) String email) {}

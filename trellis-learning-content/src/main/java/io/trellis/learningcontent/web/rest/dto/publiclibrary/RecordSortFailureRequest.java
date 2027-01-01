package io.trellis.learningcontent.web.rest.dto.publiclibrary;

import io.trellis.learningcontent.domain.video.value.SortDetail;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The type of the error an attempt to sort ended in; never its message. */
public record RecordSortFailureRequest(
    @NotBlank @Size(max = 100) @Pattern(regexp = SortDetail.ERROR_CLASS_PATTERN)
        String errorClass) {}

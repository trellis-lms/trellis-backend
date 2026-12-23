package io.trellis.classroom.web.rest;

import io.trellis.classroom.api.error.ClassroomErrorCode;
import io.trellis.platform.web.rest.VersionETags;

final class ClassroomETags {
  private ClassroomETags() {}

  static long expectedVersion(final String ifMatch) {
    return VersionETags.parse(ifMatch, ClassroomErrorCode.CLASS_INVALID_PRECONDITION);
  }
}

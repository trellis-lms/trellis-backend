package io.trellis.identity.application.port;

import io.trellis.identity.application.view.PermissionView;
import java.util.List;

/** Reads the {@code permission} table with the number of system roles that include each code. */
public interface PermissionQueries {
  List<PermissionView> list();
}

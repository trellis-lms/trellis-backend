package io.trellis.identity.web.rest;

import io.trellis.common.context.RequestContext;
import io.trellis.identity.application.usecase.authorization.ListPermissionsUseCase;
import io.trellis.identity.application.view.PermissionView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Administrator read surface over the permission table. */
@RestController
@RequestMapping("/api/permissions")
@RequiredArgsConstructor
class PermissionController {
  private final ListPermissionsUseCase listPermissions;

  @GetMapping
  List<PermissionView> listPermissions(final RequestContext ctx) {
    return listPermissions.execute(ctx);
  }
}

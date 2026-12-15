package io.trellis.app.platform.application.usecase.maintenance;

import io.trellis.app.platform.application.support.MaintenanceStateCache;
import io.trellis.app.platform.application.view.MaintenanceStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Public on purpose: the maintenance page must render for visitors who cannot sign in. Reads
 * through {@link MaintenanceStateCache}, the same short-lived copy the gate uses, so an anonymous
 * poll never reaches the database; the state can be at most one cache TTL old on a node other than
 * the one that took a write.
 */
@Service
@RequiredArgsConstructor
public class GetMaintenanceStatusUseCase {
  private final MaintenanceStateCache cache;

  public MaintenanceStatus execute() {
    return cache.current();
  }
}

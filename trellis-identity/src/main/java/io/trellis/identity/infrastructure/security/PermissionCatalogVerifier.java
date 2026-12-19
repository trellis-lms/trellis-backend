package io.trellis.identity.infrastructure.security;

import io.trellis.common.security.Permission;
import io.trellis.common.security.PermissionRegistry;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.infrastructure.persistence.authorization.PermissionEntity;
import io.trellis.identity.infrastructure.persistence.authorization.PermissionRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.dao.DataAccessException;

/**
 * Checks the {@code permission} table, which Liquibase owns, against the {@code @PermissionCatalog}
 * classes, which are what {@code @RequiresPermission} enforces.
 *
 * <p>A code the application declares but the table lacks means a migration is missing, and an
 * administration screen would hide a permission that is live: startup fails. A row and a catalog
 * that name different modules mean one was edited by hand: startup fails. A row no catalog declares
 * only warns, because a rollback to an earlier build legitimately meets rows for permissions that
 * version does not declare yet, and refusing to start would turn that into an outage.
 */
@Slf4j
@RequiredArgsConstructor
public class PermissionCatalogVerifier implements SmartInitializingSingleton {

  private final PermissionRepository table;
  private final PermissionRegistry registry;

  @Override
  public void afterSingletonsInstantiated() {
    final List<PermissionEntity> rows;
    try {
      rows = table.findAll();
    } catch (DataAccessException unavailable) {
      // Setup mode runs before the schema exists, and a consumer deployable may not own this table.
      log.atDebug().setCause(unavailable).log("Skipping permission check: table not readable");
      return;
    }
    final Map<String, String> modulesByCode =
        rows.stream()
            .collect(Collectors.toMap(PermissionEntity::getCode, PermissionEntity::getModule));

    final List<String> missing = new ArrayList<>();
    final Map<String, String> mismatched = new TreeMap<>();
    for (final Map.Entry<Permission, String> declared : registry.modules().entrySet()) {
      final String code = declared.getKey().value();
      final String storedModule = modulesByCode.get(code);
      if (storedModule == null) {
        missing.add(code);
      } else if (!storedModule.equals(declared.getValue())) {
        mismatched.put(code, "row=" + storedModule + ", code=" + declared.getValue());
      }
    }
    if (!missing.isEmpty() || !mismatched.isEmpty()) {
      throw new IllegalStateException(
          IdentityMessages.PERMISSION_CATALOG_MISMATCH.formatted(
              missing.stream().sorted().toList(), mismatched));
    }

    final Set<String> declaredCodes =
        registry.all().stream().map(Permission::value).collect(Collectors.toSet());
    final List<String> undeclared =
        modulesByCode.keySet().stream()
            .filter(code -> !declaredCodes.contains(code))
            .sorted()
            .toList();
    if (!undeclared.isEmpty()) {
      log.atWarn()
          .addKeyValue("permissions", undeclared)
          .log("permission table lists codes that no catalog declares; nothing enforces them");
    }
  }
}

package io.trellis.app.video;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.learningcontent.domain.video.value.StudyTimeZones;
import io.trellis.learningcontent.infrastructure.persistence.review.StudyDaySql;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * The learner's zone is used by Java and by {@code AT TIME ZONE}. This holds the supported zones
 * against the zone names and the arithmetic of the Postgres image the tests run on.
 */
@Testcontainers
class StudyTimeZonePostgresTest {
  @Container
  private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

  @Test
  void everySupportedZoneIsAZoneNameOfPostgres() throws SQLException {
    // Given
    val known = new TreeSet<String>();
    try (val connection = connect();
        val statement = connection.createStatement();
        val rows = statement.executeQuery("SELECT name FROM pg_timezone_names")) {
      while (rows.next()) {
        known.add(rows.getString(1));
      }
    }

    // When
    val missing =
        ZoneId.getAvailableZoneIds().stream()
            .filter(StudyTimeZones::isSupported)
            .filter(zone -> !known.contains(zone))
            .sorted()
            .toList();

    // Then
    assertEquals(List.of(), missing);
  }

  @Test
  void sqlReadsAStoredZoneAsJavaDoes() throws SQLException {
    // Given: rows may still hold names that were accepted before offsets were refused.
    val stored = List.of("Asia/Ho_Chi_Minh", "UTC", "+07:00", "GMT+7", "CET", "SystemV/PST8");

    // When / Then
    try (val connection = connect();
        val query =
            connection.prepareStatement(
                "SELECT "
                    + StudyDaySql.LEARNER_ZONE
                    + " FROM (SELECT CAST(? AS text) AS time_zone) v")) {
      for (val name : stored) {
        query.setString(1, name);
        try (val row = query.executeQuery()) {
          row.next();
          assertEquals(StudyTimeZones.zoneOf(name).getId(), row.getString(1), name);
        }
      }
    }
  }

  @Test
  void sqlAndJavaReadTheSameLocalTimeInASupportedZone() throws SQLException {
    // Given: whole and half hour offsets, both signs, summer time.
    val zones =
        List.of(
            "UTC",
            "Etc/GMT+7",
            "Etc/GMT-7",
            "Asia/Ho_Chi_Minh",
            "Asia/Kolkata",
            "Europe/Berlin",
            "America/Los_Angeles");
    val instants =
        List.of(Instant.parse("2026-01-15T12:00:00Z"), Instant.parse("2026-07-15T12:00:00Z"));
    val expected = new ArrayList<LocalDateTime>();
    val actual = new ArrayList<LocalDateTime>();

    // When
    try (val connection = connect();
        val query = connection.prepareStatement("SELECT CAST(? AS timestamptz) AT TIME ZONE ?")) {
      for (val zone : zones) {
        for (val instant : instants) {
          expected.add(LocalDateTime.ofInstant(instant, ZoneId.of(zone)));
          query.setTimestamp(1, Timestamp.from(instant));
          query.setString(2, zone);
          try (val row = query.executeQuery()) {
            row.next();
            actual.add(row.getObject(1, LocalDateTime.class));
          }
        }
      }
    }

    // Then
    assertEquals(expected, actual);
  }

  private static Connection connect() throws SQLException {
    return DriverManager.getConnection(
        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
  }
}

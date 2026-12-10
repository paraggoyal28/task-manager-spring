package com.paragcode.taskmanager.migration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Testcontainers(disabledWithoutDocker = true)
class FlywayMigrationTest {
  @Container
  private static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4.4")
      .withDatabaseName("fleet_tracker_test")
      .withUsername("test")
      .withPassword("test");

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @DynamicPropertySource
  static void registerDatasourceProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
    registry.add("spring.datasource.username", MYSQL::getUsername);
    registry.add("spring.datasource.password", MYSQL::getPassword);
  }

  @Test
  void flywayCreatesNullableShipmentLinksAndAssignmentForeignKey() {
    assertEquals("YES", isNullable("location_logs", "shipment_id"));
    assertEquals("YES", isNullable("shipments", "assigned_vehicle_id"));
    assertEquals(1, assignedVehicleForeignKeyCount());
  }

  private String isNullable(String table, String column) {
    return jdbcTemplate.queryForObject("""
        SELECT is_nullable
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = ?
          AND column_name = ?
        """, String.class, table, column);
  }

  private Integer assignedVehicleForeignKeyCount() {
    return jdbcTemplate.queryForObject("""
        SELECT COUNT(*)
        FROM information_schema.key_column_usage
        WHERE table_schema = DATABASE()
          AND table_name = 'shipments'
          AND column_name = 'assigned_vehicle_id'
          AND referenced_table_name = 'vehicles'
          AND referenced_column_name = 'vehicle_id'
        """, Integer.class);
  }
}

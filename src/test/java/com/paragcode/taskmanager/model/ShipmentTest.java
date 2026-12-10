package com.paragcode.taskmanager.model;

import com.paragcode.taskmanager.dto.ShipmentResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ShipmentTest {
  @Test
  void noArgConstructorAndAccessorsStoreLocationFields() {
    var shipment = new Shipment();
    Instant createdAt = Instant.parse("2026-01-15T10:31:00Z");
	String shipmentId = UUID.randomUUID().toString();

    shipment.setShipmentId(shipmentId);
    shipment.setStatus(ShipmentStatus.CREATED);
    shipment.setDropoff(new Coordinate(23.23, 43.34));
    shipment.setPickup(new Coordinate(56.53, 98.89));
    shipment.setCargoDescription("Electronics");
    shipment.setWeightKg(BigDecimal.valueOf(234));
	shipment.setCreatedAt(createdAt);

    assertEquals(shipmentId, shipment.getShipmentId());
    assertEquals(ShipmentStatus.CREATED, shipment.getStatus());
    assertEquals(56.53, shipment.getPickup().getLatitude());
    assertEquals(98.89, shipment.getPickup().getLongitude());
    assertEquals(23.23, shipment.getDropoff().getLatitude());
    assertEquals(43.34, shipment.getDropoff().getLongitude());
    assertEquals(BigDecimal.valueOf(234), shipment.getWeightKg());
	assertEquals("Electronics", shipment.getCargoDescription());
	assertEquals(createdAt, shipment.getCreatedAt());
  }

  @Test
  void onCreateSetsCreatedAtOnlyWhenMissing() {

    var shipment = new Shipment();
    shipment.setShipmentId("SHIP-7");
    Instant before = Instant.now();

	  shipment.onCreate();

    Instant createdAt = shipment.getCreatedAt();
    Instant after = Instant.now();
    assertNotNull(createdAt);
    assertFalse(createdAt.isBefore(before));
    assertFalse(createdAt.isAfter(after));

    Instant existingCreatedAt = Instant.parse("2026-01-01T00:00:00Z");
	shipment.setCreatedAt(existingCreatedAt);
	shipment.onCreate();
    assertEquals(existingCreatedAt, shipment.getCreatedAt());
  }

  @Test
  void responseIncludesAssignedVehicleIdWhenPresent() {
    Vehicle vehicle = new Vehicle();
    vehicle.setVehicleId(42L);
    Shipment shipment = new Shipment(
        "SHIP-8",
        new Coordinate(37.0, -122.0),
        new Coordinate(34.0, -118.0),
        "Electronics",
        BigDecimal.valueOf(250.23),
        vehicle
    );

    assertEquals(42L, ShipmentResponse.fromEntity(shipment).assignedVehicleId());
  }

  @Test
  void responseHasNoAssignedVehicleIdWhenUnassigned() {
    Shipment shipment = new Shipment(
        "SHIP-9",
        new Coordinate(37.0, -122.0),
        new Coordinate(34.0, -118.0),
        "Electronics",
        BigDecimal.valueOf(250.23)
    );

    assertNull(ShipmentResponse.fromEntity(shipment).assignedVehicleId());
  }
}

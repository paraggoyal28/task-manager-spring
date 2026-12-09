package com.paragcode.taskmanager.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocationLogTest {
	@Test
	void noArgConstructorAndAccessorsStoreLocationFields() {
		var log = new LocationLog();
		var vehicle = new Vehicle();
		vehicle.setVehicleId(42L);
		var shipment = new Shipment();
		shipment.setShipmentId("SHIP-7");
		Instant recordedAt = Instant.parse("2026-01-15T10:30:00Z");
		Instant createdAt = Instant.parse("2026-01-15T10:31:00Z");

		log.setId(17L);
		log.setVehicle(vehicle);
		log.setShipment(shipment);
		log.setLatitude(37.7749);
		log.setLongitude(-122.4194);
		log.setRecordedAt(recordedAt);
		log.setCreatedAt(createdAt);

		assertEquals(17L, log.getId());
		assertEquals(vehicle, log.getVehicle());
		assertEquals(shipment, log.getShipment());
		assertEquals(37.7749, log.getLatitude());
		assertEquals(-122.4194, log.getLongitude());
		assertEquals(recordedAt, log.getRecordedAt());
		assertEquals(createdAt, log.getCreatedAt());

		String description = log.toString();
		assertTrue(description.contains("vehicleId=42"));
		assertTrue(description.contains("SHIP-7"));
	}

	@Test
	void onCreateSetsCreatedAtOnlyWhenMissing() {
		var vehicle = new Vehicle();
		vehicle.setVehicleId(42L);
		var shipment = new Shipment();
		shipment.setShipmentId("SHIP-7");
		var log = new LocationLog(vehicle, shipment, 37.0, -122.0, Instant.now());
		Instant before = Instant.now();

		log.onCreate();

		Instant createdAt = log.getCreatedAt();
		Instant after = Instant.now();
		assertNotNull(createdAt);
		assertFalse(createdAt.isBefore(before));
		assertFalse(createdAt.isAfter(after));

		Instant existingCreatedAt = Instant.parse("2026-01-01T00:00:00Z");
		log.setCreatedAt(existingCreatedAt);
		log.onCreate();
		assertEquals(existingCreatedAt, log.getCreatedAt());
	}
}

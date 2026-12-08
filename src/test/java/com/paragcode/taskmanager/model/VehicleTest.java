package com.paragcode.taskmanager.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class VehicleTest {
	@Test
	void toStringIncludesVehicleDetails() {
		var vehicle = new Vehicle();
		vehicle.setVehicleId(12L);
		vehicle.setRegistrationNumber("TRK-42");
		vehicle.setModel("Box Truck");
		vehicle.setCapacity(10);
		vehicle.setStatus(VehicleStatus.ACTIVE);

		String description = vehicle.toString();

		assertTrue(description.contains("vehicleId=12"));
		assertTrue(description.contains("registrationNumber='TRK-42'"));
		assertTrue(description.contains("model='Box Truck'"));
		assertTrue(description.contains("capacity=10"));
		assertTrue(description.contains("status=ACTIVE"));
	}
}

package com.paragcode.taskmanager.dto;

import com.paragcode.taskmanager.model.Shipment;
import com.paragcode.taskmanager.model.ShipmentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record ShipmentResponse(
		String shipmentId,
		Double pickupLatitude,
		Double pickupLongitude,
		Double dropoffLatitude,
		Double dropoffLongitude,
		String cargoDescription,
		BigDecimal weightKg,
		ShipmentStatus status,
		Instant createdAt,
		Long assignedVehicleId
) {
	public static ShipmentResponse fromEntity(Shipment shipment) {
		return new ShipmentResponse(
				shipment.getShipmentId(),
				shipment.getPickup().getLatitude(),
				shipment.getPickup().getLongitude(),
				shipment.getDropoff().getLatitude(),
				shipment.getDropoff().getLongitude(),
				shipment.getCargoDescription(),
				shipment.getWeightKg(),
				shipment.getStatus(),
				shipment.getCreatedAt(),
				shipment.getAssignedVehicle() == null ? null : shipment.getAssignedVehicle().getVehicleId()
		);
	}
}
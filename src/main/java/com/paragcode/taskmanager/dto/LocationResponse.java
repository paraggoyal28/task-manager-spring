package com.paragcode.taskmanager.dto;

import com.paragcode.taskmanager.model.LocationLog;

import java.time.Instant;

public record LocationResponse(
    Long id,
    Long vehicleId,
    String shipmentId,
    Double latitude,
    Double longitude,
    Instant recordedAt,
    Instant createdAt) {
  public static LocationResponse fromEntity(LocationLog log) {
    return new LocationResponse(
        log.getId(),
        log.getVehicle().getVehicleId(),
        log.getShipment() == null ? null : log.getShipment().getShipmentId(),
        log.getLatitude(),
        log.getLongitude(),
        log.getRecordedAt(),
        log.getCreatedAt());
  }
}


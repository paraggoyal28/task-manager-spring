package com.paragcode.taskmanager.dto;

import com.paragcode.taskmanager.model.LocationLog;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

public record LocationResponse(
    Long id,
    @NotBlank
    String vehicleId,
    @NotBlank
    String shipmentId,
    Double latitude,
    Double longitude,
    Instant recordedAt,
    Instant createdAt) {
  public static LocationResponse fromEntity(LocationLog log) {
    return new LocationResponse(
        log.getId(),
        log.getVehicleId(),
        log.getShipmentId(),
        log.getLatitude(),
        log.getLongitude(),
        log.getRecordedAt(),
        log.getCreatedAt());
  }
}


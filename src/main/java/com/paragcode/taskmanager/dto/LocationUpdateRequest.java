package com.paragcode.taskmanager.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record LocationUpdateRequest(
        @NotNull(message = "vehicleId is required")
        @Positive(message = "vehicleId must be a positive number")
        Long vehicleId,

        @Size(max = 64, message = "shipmentId must be at most 64 characters")
        @NotNull
        String shipmentId,

        @NotNull(message = "latitude is required")
        @DecimalMin(value = "-90.0", message = "latitude must be greater than or equal to -90.0")
        @DecimalMax(value = "90.0", message = "latitude must be less than or equal to 90.0")
        Double latitude,

        @NotNull(message = "longitude is required")
        @DecimalMin(value = "-180.0", message = "longitude must be greater than or equal to -180.0")
        @DecimalMax(value = "180.0", message = "longitude must be less than or equal to 180.0")
        Double longitude,

        @PastOrPresent(message = "recordedAt cannot be in the future")
        Instant recordedAt
) {}

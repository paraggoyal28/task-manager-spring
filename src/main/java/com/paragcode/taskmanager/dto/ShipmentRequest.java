package com.paragcode.taskmanager.dto;

import com.paragcode.taskmanager.model.VehicleStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ShipmentRequest(
		@NotNull(message = "pickup latitude is required")
		@DecimalMin(value = "-90.0", message = "latitude must be greater than or equal to -90.0")
		@DecimalMax(value = "90.0", message = "latitude must be less than or equal to 90.0")
		Double pickupLatitude,

		@NotNull(message = "pickup longitude is required")
		@DecimalMin(value = "-180.0", message = "longitude must be greater than or equal to -180.0")
		@DecimalMax(value = "180.0", message = "longitude must be less than or equal to 180.0")
		Double pickupLongitude,

		@NotNull(message = "dropoff latitude is required")
		@DecimalMin(value = "-90.0", message = "latitude must be greater than or equal to -90.0")
		@DecimalMax(value = "90.0", message = "latitude must be less than or equal to 90.0")
		Double dropoffLatitude,

		@NotNull(message = "dropoff longitude is required")
		@DecimalMin(value = "-180.0", message = "longitude must be greater than or equal to -180.0")
		@DecimalMax(value = "180.0", message = "longitude must be less than or equal to 180.0")
		Double dropoffLongitude,

		@NotBlank @Size(max = 255) String cargoDescription,

		@NotNull(message = "cargo weight is required")
		@DecimalMin(value = "0.01", message = "weight must be greater than zero")
		@Digits(integer = 8, fraction = 2, message = "weight must have at most 8 integer and 2 decimal digits")
		BigDecimal weightKg
) {}
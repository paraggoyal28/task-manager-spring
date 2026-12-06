package com.paragcode.taskmanager.dto;

import com.paragcode.taskmanager.model.VehicleStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VehicleRequest(
		@NotBlank @Size(max = 64) String registrationNumber,
		@NotBlank @Size(max = 100) String model,
		@NotNull @Min(1) Integer capacity,
		@NotNull VehicleStatus status
) {}
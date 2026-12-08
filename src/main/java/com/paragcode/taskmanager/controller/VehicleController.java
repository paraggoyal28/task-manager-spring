package com.paragcode.taskmanager.controller;

import com.paragcode.taskmanager.dto.VehicleRequest;
import com.paragcode.taskmanager.model.Vehicle;
import com.paragcode.taskmanager.model.VehicleStatus;
import com.paragcode.taskmanager.service.VehicleService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {
    private static Logger logger = LoggerFactory.getLogger(VehicleController.class);

	private final VehicleService vehicleService;

	public VehicleController(VehicleService vehicleService) {
		this.vehicleService = vehicleService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public Vehicle addVehicle(@Valid @RequestBody VehicleRequest vehicle) {
		return vehicleService.registerVehicle(vehicle);
	}

	@GetMapping("/{id}")
	public Vehicle getVehicle(@PathVariable Long id) {
		return vehicleService.getVehicleById(id);
	}

	@GetMapping
	public Page<Vehicle> getVehicles(@RequestParam(value = "page", defaultValue = "0") @Min(0) int page,
									 @RequestParam(value = "size", defaultValue = "20") @Min(1) @Max(100) int size,
									 @RequestParam(value = "status", required = false) VehicleStatus status,
									 @RequestParam(value = "model", required = false) String model,
									 @RequestParam(value = "registrationNumber", required = false) String registrationNumber) {
		return vehicleService.getAllVehicles(page, size, status, model, registrationNumber);
	}

	@PutMapping("/{id}")
	public Vehicle updateVehicle(@PathVariable Long id,
								 @Valid @RequestBody VehicleRequest vehicleRequest) {
		return vehicleService.updateVehicle(id, vehicleRequest);
	}
}

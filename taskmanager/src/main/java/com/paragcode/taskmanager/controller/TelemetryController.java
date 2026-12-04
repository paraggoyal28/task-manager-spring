package com.paragcode.taskmanager.controller;

import com.paragcode.taskmanager.model.LocationLog;
import com.paragcode.taskmanager.model.LocationResponse;
import com.paragcode.taskmanager.repository.LocationLogRepository;
import com.paragcode.taskmanager.service.LocationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api")
public class TelemetryController {

	private final LocationService locationService;

	@Autowired
	public TelemetryController(LocationService locationService) {
		this.locationService = locationService;
	}

	@Autowired
	LocationLogRepository locationLogRepository;

	@PostMapping("/locations")
	@ResponseStatus(HttpStatus.CREATED)
	public LocationLog addLocation(@Valid @RequestBody LocationLog location) {
		System.out.println("Location " + location);
		return locationLogRepository.save(location);
	}

	@GetMapping("/vehicles/{vehicleId}/latest")
	public LocationResponse getLatest(@PathVariable String vehicleId) {
		return locationService.getLatestLocation(vehicleId);
	}

	@GetMapping("/vehicles/{vehicleId}/locations")
	public List<LocationResponse> getVehicleLocations(
			@PathVariable String vehicleId,
			@RequestParam(required = false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant from,
			@RequestParam(required = false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant to,
			@RequestParam(required = false) Integer pageNo,
			@RequestParam(required = false) Integer pageSize) {
		return locationService.getVehicleHistoryPaged(vehicleId, from, to, pageNo, pageSize);
	}

	@GetMapping("/shipments/{shipmentId}/locations")
	public List<LocationResponse> getShipmentLocations(@PathVariable String shipmentId) {
		return locationService.getShipmentRoute(shipmentId);
	}
}

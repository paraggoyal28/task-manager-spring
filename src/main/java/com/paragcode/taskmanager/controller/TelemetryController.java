package com.paragcode.taskmanager.controller;

import com.paragcode.taskmanager.dto.LocationResponse;
import com.paragcode.taskmanager.dto.LocationUpdateRequest;
import com.paragcode.taskmanager.dto.ShipmentDistanceResponse;
import com.paragcode.taskmanager.service.LocationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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

	@PostMapping("/locations")
	@ResponseStatus(HttpStatus.CREATED)
	public LocationResponse addLocation(@Valid @RequestBody LocationUpdateRequest location) {
		return locationService.recordLocation(location);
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
			@RequestParam(required = false, defaultValue = "0") @Min(0) Integer pageNo,
			@RequestParam(required = false, defaultValue = "20") @Min(1) @Max(100) Integer pageSize) {
		return locationService.getVehicleHistoryPaged(vehicleId, from, to, pageNo, pageSize);
	}

	@GetMapping("/shipments/{shipmentId}/locations")
	public List<LocationResponse> getShipmentLocations(@PathVariable String shipmentId) {
		return locationService.getShipmentRoute(shipmentId);
	}

	@GetMapping("/shipments/{shipmentId}/distance")
	public ShipmentDistanceResponse getShipmentDistance(
			@PathVariable String shipmentId
	) {
		List<LocationResponse> route = locationService.getShipmentRoute(shipmentId);
		double distanceKm = locationService.calculateTotalDistanceKm(route);
		return  new ShipmentDistanceResponse(shipmentId, distanceKm);
	}
}

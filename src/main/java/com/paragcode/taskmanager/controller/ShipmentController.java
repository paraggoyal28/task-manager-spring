package com.paragcode.taskmanager.controller;

import com.paragcode.taskmanager.dto.ShipmentRequest;
import com.paragcode.taskmanager.dto.ShipmentResponse;
import com.paragcode.taskmanager.dto.VehicleRequest;
import com.paragcode.taskmanager.model.Shipment;
import com.paragcode.taskmanager.model.ShipmentStatus;
import com.paragcode.taskmanager.model.Vehicle;
import com.paragcode.taskmanager.model.VehicleStatus;
import com.paragcode.taskmanager.service.ShipmentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;


@RestController
@RequestMapping("/api/shipments")
public class ShipmentController {
	private static Logger logger = LoggerFactory.getLogger(ShipmentController.class);

	private final ShipmentService shipmentService;

	@Autowired
	public ShipmentController(ShipmentService shipmentService) {
		this.shipmentService = shipmentService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ShipmentResponse addShipment(@Valid @RequestBody ShipmentRequest shipmentRequest) {
		return shipmentService.addShipment(shipmentRequest);
	}

	@PostMapping("/{id}/assign")
	public ShipmentResponse assignShipment(@PathVariable String id) {
		return shipmentService.assignToNearestVehicle(id);
	}

	@GetMapping("/{id}")
	public ShipmentResponse getShipment(@PathVariable String id) {
		return shipmentService.getShipmentById(id);
	}

	@GetMapping
	public List<ShipmentResponse> getShipments(@RequestParam(value = "page", defaultValue = "0") @Min(0) int page,
											   @RequestParam(value = "size", defaultValue = "20") @Min(1) @Max(100) int size,
											   @RequestParam(value = "status", required = false) ShipmentStatus status) {
		return shipmentService.getAllShipments(page, size, status);
	}

	@PutMapping("/{id}")
	public ShipmentResponse updateShipment(@PathVariable String id,
								   @Valid @RequestBody ShipmentRequest shipmentRequest) {
		return shipmentService.updateShipment(id, shipmentRequest);
	}

	@PutMapping("/{id}/status")
	public ShipmentResponse updateShipmentStatus(@PathVariable String id,
												 @RequestParam ShipmentStatus status) {
		return shipmentService.updateShipmentStatus(id, status);
	}
}

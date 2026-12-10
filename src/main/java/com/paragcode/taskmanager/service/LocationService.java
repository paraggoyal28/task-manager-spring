package com.paragcode.taskmanager.service;

import com.paragcode.taskmanager.model.LocationLog;
import com.paragcode.taskmanager.model.Shipment;
import com.paragcode.taskmanager.model.Vehicle;
import com.paragcode.taskmanager.dto.LocationResponse;
import com.paragcode.taskmanager.dto.LocationUpdateRequest;
import com.paragcode.taskmanager.error.InvalidStatusException;
import com.paragcode.taskmanager.repository.LocationLogRepository;
import com.paragcode.taskmanager.repository.ShipmentRepository;
import com.paragcode.taskmanager.repository.VehicleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional(readOnly = true)
public class LocationService {
	private final LocationLogRepository locationLogRepository;
	private final VehicleRepository vehicleRepository;
	private final ShipmentRepository shipmentRepository;
	private static final int MAX_PAGE_SIZE = 100;

	public LocationService(LocationLogRepository locationLogRepository,
						   VehicleRepository vehicleRepository,
						   ShipmentRepository shipmentRepository) {
		this.locationLogRepository = locationLogRepository;
		this.vehicleRepository = vehicleRepository;
		this.shipmentRepository = shipmentRepository;
	}

    @Transactional
	public LocationResponse recordLocation(LocationUpdateRequest request) {
		Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
				.orElseThrow(() -> new NoSuchElementException(
						"Vehicle with id " + request.vehicleId() + " not found"));
		Shipment shipment = request.shipmentId() == null ? null : shipmentRepository.findById(request.shipmentId())
				.orElseThrow(() -> new NoSuchElementException(
						"Shipment with id " + request.shipmentId() + " not found"));
		if (shipment != null && (shipment.getAssignedVehicle() == null
				|| shipment.getAssignedVehicle().getVehicleId() != vehicle.getVehicleId())) {
			throw new InvalidStatusException(
					"Location vehicle must match the vehicle assigned to the shipment");
		}
		Instant timestamp = request.recordedAt() != null ? request.recordedAt() : Instant.now();
		LocationLog log = new LocationLog(
				vehicle,
				shipment,
				request.latitude(),
				request.longitude(),
				timestamp
		);
		LocationLog saved = locationLogRepository.save(log);
		return LocationResponse.fromEntity(saved);
	}

	public LocationResponse getLatestLocation(Long vehicleId) {
		return locationLogRepository.findFirstByVehicle_VehicleIdOrderByRecordedAtDesc(vehicleId)
				.map(LocationResponse::fromEntity)
				.orElseThrow(() -> new NoSuchElementException("No location logs found for vehicle Id: " + vehicleId));
	}


	public List<LocationResponse> getVehicleHistoryPaged(Long vehicleId, Instant from, Instant to, int page, int size) {
		if (page < 0) {
			throw new IllegalArgumentException("'page' must be 0 or greater");
		}

		if (size < 1 || size > MAX_PAGE_SIZE) {
			throw new IllegalArgumentException("'size' must be between 1 and  " + MAX_PAGE_SIZE);
		}

		Instant effectiveTo = to != null ? to : Instant.now();
		Instant effectiveFrom = from != null  ? from :
				effectiveTo.minus(7, ChronoUnit.DAYS);


		if (effectiveFrom.isAfter(effectiveTo)) {
			throw new IllegalArgumentException("'from' timestamp must be on or before 'to' timestamp");
		}

		Pageable pageable = Pageable.ofSize(size).withPage(page);

		Page<LocationLog> logs = locationLogRepository
				.findByVehicle_VehicleIdAndRecordedAtBetweenOrderByRecordedAtAsc(vehicleId,
						effectiveFrom,
						effectiveTo,
						pageable);

		if (logs.isEmpty()) {
			throw new NoSuchElementException("No location logs found for vehicleId: " + vehicleId);
		}

		return logs.stream().map(LocationResponse::fromEntity).toList();
	}

	public List<LocationResponse> getShipmentRoute(String shipmentId) {
		List<LocationLog> logs = locationLogRepository.findByShipment_ShipmentIdOrderByRecordedAtAsc(shipmentId);
		if (logs.isEmpty()) {
			throw new NoSuchElementException("No location logs found for shipmentId: "  + shipmentId);
		}

		return logs.stream().map(LocationResponse::fromEntity).toList();
	}

	public double calculateTotalDistanceKm(List<LocationResponse> routePoints) {
		if (routePoints == null || routePoints.size() < 2) {
			return 0.0;
		}

		double totalKm = 0.0;
		for (int i = 1; i < routePoints.size(); ++i) {
			LocationResponse prev = routePoints.get(i-1);
			LocationResponse curr = routePoints.get(i);
			totalKm += GeoDistanceCalculator.distanceKm(
					prev.latitude(),
					prev.longitude(),
					curr.latitude(),
					curr.longitude()
			);
		}

		return Math.round(totalKm * 1000.0)/1000.0;
	}
}

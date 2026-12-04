package com.paragcode.taskmanager.service;

import com.paragcode.taskmanager.model.LocationLog;
import com.paragcode.taskmanager.model.LocationResponse;
import com.paragcode.taskmanager.model.LocationUpdateRequest;
import com.paragcode.taskmanager.repository.LocationLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAmount;
import java.time.temporal.TemporalUnit;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional(readOnly = true)
public class LocationService {
	private final LocationLogRepository locationLogRepository;
	private static final int MAX_PAGE_SIZE = 100;

	public LocationService(LocationLogRepository locationLogRepository) {
		this.locationLogRepository = locationLogRepository;
	}

    @Transactional
	public LocationResponse recordLocation(LocationUpdateRequest request) {
		Instant timestamp = request.recordedAt() != null ? request.recordedAt() : Instant.now();
		LocationLog log = new LocationLog(
				request.vehicleId(),
				request.shipmentId(),
				request.latitude(),
				request.longitude(),
				timestamp
		);
		LocationLog saved = locationLogRepository.save(log);
		return LocationResponse.fromEntity(saved);
	}

	public LocationResponse getLatestLocation(String vehicleId) {
		return locationLogRepository.findFirstByVehicleIdOrderByRecordedAtDesc(vehicleId)
				.map(LocationResponse::fromEntity)
				.orElseThrow(() -> new NoSuchElementException("No location logs found for vehicle Id: " + vehicleId));
	}

	public List<LocationResponse> getVehicleHistory(String vehicleId, Instant from, Instant to) {
		Instant effectiveFrom = from != null ? from : Instant.now().minus(7, ChronoUnit.DAYS);
		Instant effectiveTo = to != null ? to : Instant.now();

		if (effectiveFrom.isAfter(effectiveTo)) {
			throw new IllegalArgumentException("'from' timestamp must be on or before 'to' timestamp");
		}

		List<LocationLog> logs = locationLogRepository
				.findByVehicleIdAndRecordedAtBetweenOrderByRecordedAtAsc(vehicleId, effectiveFrom, effectiveTo);

		if (logs.isEmpty()) {
			throw new NoSuchElementException("No location logs found for vehicleId: " + vehicleId);
		}

		return logs.stream().map(LocationResponse::fromEntity).toList();
	}

	public List<LocationResponse> getVehicleHistoryPaged(String vehicleId, Instant from, Instant to, int page, int size) {
		if (page < 0) {
			throw new IllegalArgumentException("'page' must be 0 or greater");
		}

		if (size < 1 || size > MAX_PAGE_SIZE) {
			throw new IllegalArgumentException("'size' must be between 1 and  " + MAX_PAGE_SIZE);
		}

		Instant effectiveFrom = from != null ? from : Instant.now().minus(7, ChronoUnit.DAYS);
		Instant effectiveTo = to != null ? to : Instant.now();

		if (effectiveFrom.isAfter(effectiveTo)) {
			throw new IllegalArgumentException("'from' timestamp must be on or before 'to' timestamp");
		}

		Pageable pageable = Pageable.ofSize(size).withPage(page);

		Page<LocationLog> logs = locationLogRepository
				.findByVehicleIdAndRecordedAtBetweenOrderByRecordedAtAsc(vehicleId,
						effectiveFrom,
						effectiveTo,
						pageable);

		if (logs.isEmpty()) {
			throw new NoSuchElementException("No location logs found for vehicleId: " + vehicleId);
		}

		return logs.stream().map(LocationResponse::fromEntity).toList();
	}

	public List<LocationResponse> getShipmentRoute(String shipmentId) {
		List<LocationLog> logs = locationLogRepository.findByShipmentIdOrderByRecordedAtAsc(shipmentId);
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

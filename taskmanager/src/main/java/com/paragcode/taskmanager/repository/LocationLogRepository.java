package com.paragcode.taskmanager.repository;

import com.paragcode.taskmanager.model.LocationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface LocationLogRepository extends JpaRepository<LocationLog, Long> {

	// Latest QPS ping for a single vehicle
	Optional<LocationLog> findFirstByVehicleIdOrderByRecordedAtDesc(String vehicleId);

	// Recent pings for a shipment in chronological order
	List<LocationLog> findByVehicleIdAndRecordedAtBetweenOrderByRecordedAtAsc(String vehicleId,
																			  Instant from,
																			  Instant to);


	// Pings for a vehicle within a time window (useful for trip history)
	List<LocationLog> findByShipmentIdOrderByRecordedAtAsc(
			String shipmentId
	);

	Page<LocationLog> findByVehicleIdAndRecordedAtBetweenOrderByRecordedAtAsc(
			String vehicleId,
			Instant from,
			Instant to,
			Pageable pageable
	);
}

package com.paragcode.taskmanager.repository;

import com.paragcode.taskmanager.model.LocationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface LocationLogRepository extends JpaRepository<LocationLog, Long> {

	Optional<LocationLog> findFirstByVehicle_VehicleIdOrderByRecordedAtDesc(Long vehicleId);

	List<LocationLog> findByShipment_ShipmentIdOrderByRecordedAtAsc(
			String shipmentId
	);

	Page<LocationLog> findByVehicle_VehicleIdAndRecordedAtBetweenOrderByRecordedAtAsc(
			Long vehicleId,
			Instant from,
			Instant to,
			Pageable pageable
	);
}

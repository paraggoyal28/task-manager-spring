package com.paragcode.taskmanager.repository;

import com.paragcode.taskmanager.model.Shipment;
import com.paragcode.taskmanager.model.ShipmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ShipmentRepository extends JpaRepository<Shipment, String> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT s FROM Shipment s WHERE s.shipmentId = :shipmentId")
	Optional<Shipment> findByIdForUpdate(@Param("shipmentId") String shipmentId);

	@Query("""
			SELECT s from Shipment s
					WHERE (:status is NULL
									OR s.status = :status)
		""")
	Page<Shipment> search(
			@Param("status") ShipmentStatus status,
			Pageable pageable);

	boolean existsByAssignedVehicle_VehicleIdAndStatusIn(
			Long vehicleId,
			List<ShipmentStatus> statuses);
}

package com.paragcode.taskmanager.repository;

import com.paragcode.taskmanager.model.Shipment;
import com.paragcode.taskmanager.model.ShipmentStatus;
import com.paragcode.taskmanager.model.Vehicle;
import com.paragcode.taskmanager.model.VehicleStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShipmentRepository extends JpaRepository<Shipment, String> {
	@Query("""
			SELECT s from Shipment s
					WHERE (:status is NULL
									OR s.status = :status)
		""")
	Page<Shipment> search(
			@Param("status") ShipmentStatus status,
			Pageable pageable);
}

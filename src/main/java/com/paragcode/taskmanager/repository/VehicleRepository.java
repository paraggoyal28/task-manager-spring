package com.paragcode.taskmanager.repository;

import com.paragcode.taskmanager.model.Vehicle;
import com.paragcode.taskmanager.model.VehicleStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;


@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
	Optional<Vehicle> findByRegistrationNumber(String registrationNumber);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT v FROM Vehicle v WHERE v.status = :status ORDER BY v.vehicleId")
	List<Vehicle> findAllByStatusForUpdate(@Param("status") VehicleStatus status);

	@Query("""
			SELECT v from Vehicle v
					WHERE (:registrationNumber is NULL
							OR LOWER(v.registrationNumber) LIKE LOWER(CONCAT('%', :registrationNumber, '%')))
							AND (:model is NULL
									oR LOWER(v.model) LIKE LOWER(CONCAT('%', :model, '%')))
							AND (:status is NULL
									OR v.status = :status)
		""")
	Page<Vehicle> search(
			@Param("registrationNumber") String registrationNumber,
			@Param("model") String model,
			@Param("status")VehicleStatus status,
			Pageable pageable);

	boolean existsByRegistrationNumberAndVehicleIdNot(
			String registrationNumber, Long vehicleId);
}

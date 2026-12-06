package com.paragcode.taskmanager.service;

import com.paragcode.taskmanager.dto.VehicleRequest;
import com.paragcode.taskmanager.error.DuplicateRegistrationNumberException;
import com.paragcode.taskmanager.model.Vehicle;
import com.paragcode.taskmanager.model.VehicleStatus;
import com.paragcode.taskmanager.repository.VehicleRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class VehicleServiceTest {
	@Mock
	private VehicleRepository vehicleRepository;

	@InjectMocks
	private VehicleService vehicleService;

	private VehicleRequest validRequest() {
		return new VehicleRequest(
				"TRK-42",
				"Box Truck",
				10,
				VehicleStatus.ACTIVE
		);
	}

	private DataIntegrityViolationException registrationNumberConflict() {
		var hibernateException = new ConstraintViolationException(
				"Duplicate registration number",
				new SQLException("Duplicate key"),
				"uk_vehicles_registration_number"
		);
		return new DataIntegrityViolationException(
				"Database constraint violation",
				hibernateException
		);
	}

	@Test
	public void registerRejectsRegistrationFoundByPrecheck() {
		when(vehicleRepository.findByRegistrationNumber("TRK-42"))
				.thenReturn(Optional.of(new Vehicle()));
		assertThrows(
				DuplicateRegistrationNumberException.class,
				() -> vehicleService.registerVehicle(validRequest())
		);
		verify(vehicleRepository, never()).save(any(Vehicle.class));
	}

	@Test
	public void registerMapsDatabaseRegistrationConflictDuplicateException() {
		when(vehicleRepository.findByRegistrationNumber("TRK-42"))
				.thenReturn(Optional.empty());
		when(vehicleRepository.save(any(Vehicle.class)))
				.thenThrow(registrationNumberConflict());
		assertThrows(
				DuplicateRegistrationNumberException.class,
				() -> vehicleService.registerVehicle(validRequest())
		);
	}

	@Test
	public void registerRethrowsUnrelatedIntegrityException() {
		when(vehicleRepository.findByRegistrationNumber("TRK-42"))
				.thenReturn(Optional.empty());
		var failure = new DataIntegrityViolationException("Some other constraint failure");
		when(vehicleRepository.save(any(Vehicle.class))).thenThrow(failure);

		var thrown = assertThrows(DataIntegrityViolationException.class,
				() -> vehicleService.registerVehicle(validRequest()));
		assertSame(failure, thrown);
	}

	@Test
	public void updateMapsDatabaseRegistrationConflictToDuplicateException() {
		var existing = new Vehicle();

		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(existing));
		when(vehicleRepository.existsByRegistrationNumberAndVehicleIdNot("TRK-42", 1L))
				.thenReturn(false);
		when(vehicleRepository.save(existing)).thenThrow(registrationNumberConflict());
		assertThrows(DuplicateRegistrationNumberException.class,
				() -> vehicleService.updateVehicle(1L, validRequest()));
	}
}

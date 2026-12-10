package com.paragcode.taskmanager.service;

import com.paragcode.taskmanager.dto.VehicleRequest;
import com.paragcode.taskmanager.error.DuplicateRegistrationNumberException;
import com.paragcode.taskmanager.error.InvalidStatusException;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
				10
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
		existing.setStatus(VehicleStatus.IDLE);
		existing.setCapacity(100);
		existing.setRegistrationNumber("TRK-23");

		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(existing));
		when(vehicleRepository.existsByRegistrationNumberAndVehicleIdNot("TRK-42", 1L))
				.thenReturn(false);
		when(vehicleRepository.save(existing)).thenThrow(registrationNumberConflict());
		assertThrows(DuplicateRegistrationNumberException.class,
				() -> vehicleService.updateVehicle(1L, validRequest()));
	}

	@Test
	public void registerSavesNewVehicle() {
		when(vehicleRepository.findByRegistrationNumber("TRK-42"))
				.thenReturn(Optional.empty());
		when(vehicleRepository.save(any(Vehicle.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		Vehicle saved = vehicleService.registerVehicle(validRequest());
		assertEquals("TRK-42", saved.getRegistrationNumber());
		assertEquals("Box Truck", saved.getModel());
		assertEquals(10, saved.getCapacity());
		assertEquals(VehicleStatus.IDLE, saved.getStatus());
	}

	@Test
	public void getVehicleByIdReturnsVehicle() {
		Vehicle expected = new Vehicle();
		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(expected));
		assertSame(expected, vehicleService.getVehicleById(1L));
	}

	@Test
	public void getVehicleByIdThrowsWhenVehicleIsMissing() {
		when(vehicleRepository.findById(99L)).thenReturn(Optional.empty());
		assertThrows(NoSuchElementException.class, () -> vehicleService.getVehicleById(99L));
	}

	@Test
	public void getAllVehiclesPassesFiltersAndPageToRepository() {
		Vehicle vehicle = new Vehicle();
		vehicle.setStatus(VehicleStatus.IDLE);

		Page<Vehicle> expected = new PageImpl<>(List.of(vehicle));
		var pageable = PageRequest.of(2, 10);

		when(vehicleRepository.search("TRK", "Truck", VehicleStatus.IDLE, pageable)).thenReturn(expected);
		Page<Vehicle> result = vehicleService.getAllVehicles(2, 10, VehicleStatus.IDLE, "Truck", "TRK");
		assertSame(expected, result);
		verify(vehicleRepository).search("TRK", "Truck", VehicleStatus.IDLE, pageable);
	}

	@Test
	public void updateRejectsAssignedVehicle() {
		Vehicle vehicle = new Vehicle();
		vehicle.setStatus(VehicleStatus.ASSIGNED);
		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
		assertThrows(InvalidStatusException.class, () -> vehicleService.updateVehicle(1L, validRequest()));
		verify(vehicleRepository, never()).save(any(Vehicle.class));
	}

	@Test
	public void updateRejectsRegistrationAlreadyUsedByAnotherVehicle() {
		Vehicle vehicle = new Vehicle();
		vehicle.setStatus(VehicleStatus.IDLE);
		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
		when(vehicleRepository.existsByRegistrationNumberAndVehicleIdNot("TRK-42", 1L))
				.thenReturn(true);
		assertThrows(DuplicateRegistrationNumberException.class, () -> vehicleService.updateVehicle(1L, validRequest()));
		verify(vehicleRepository, never()).save(any(Vehicle.class));
	}

	@Test
	public void updateSavesVehicleWhenRegistrationIsAvailable() {
		Vehicle existing = new Vehicle();
		existing.setStatus(VehicleStatus.IDLE);
		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(existing));
		when(vehicleRepository.existsByRegistrationNumberAndVehicleIdNot("TRK-42", 1L))
				.thenReturn(false);
		when(vehicleRepository.save(existing)).thenReturn(existing);
		Vehicle updated = vehicleService.updateVehicle(1L, validRequest());
		assertSame(existing, updated);
		assertEquals("TRK-42", updated.getRegistrationNumber());
		assertEquals("Box Truck", updated.getModel());
		assertEquals(10, updated.getCapacity());
		assertEquals(VehicleStatus.IDLE, updated.getStatus());
	}

	@Test
	public void updateRethrowsUnrelatedIntegrityFailure() {
		Vehicle existing = new Vehicle();
		existing.setStatus(VehicleStatus.IDLE);

		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(existing));
		when(vehicleRepository.existsByRegistrationNumberAndVehicleIdNot("TRK-42", 1L))
				.thenReturn(false);
		var failure = new DataIntegrityViolationException("Some other constraint failed");
		when(vehicleRepository.save(existing)).thenThrow(failure);
		var thrown = assertThrows(
				DataIntegrityViolationException.class,
				() -> vehicleService.updateVehicle(1L, validRequest())
		);
		assertSame(failure, thrown);
	}

	@Test
	public void updateThrowsWhenVehicleIsMissing() {
		when(vehicleRepository.findById(99L)).thenReturn(Optional.empty());
		assertThrows(NoSuchElementException.class,
				()->vehicleService.updateVehicle(99L, validRequest()));
	}
}

package com.paragcode.taskmanager.service;

import com.paragcode.taskmanager.dto.LocationResponse;
import com.paragcode.taskmanager.dto.LocationUpdateRequest;
import com.paragcode.taskmanager.error.InvalidStatusException;
import com.paragcode.taskmanager.model.Coordinate;
import com.paragcode.taskmanager.model.LocationLog;
import com.paragcode.taskmanager.model.Shipment;
import com.paragcode.taskmanager.model.Vehicle;
import com.paragcode.taskmanager.repository.LocationLogRepository;
import com.paragcode.taskmanager.repository.ShipmentRepository;
import com.paragcode.taskmanager.repository.VehicleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class LocationServiceTest {
	@Mock
	private LocationLogRepository repository;

	@Mock
	private VehicleRepository vehicleRepository;

	@Mock
	private ShipmentRepository shipmentRepository;

	@InjectMocks
	private LocationService service;

	private Vehicle vehicle(Long id) {
		Vehicle vehicle = new Vehicle();
		vehicle.setVehicleId(id);
		return vehicle;
	}

	private Shipment shipment(String id) {
		Shipment shipment = new Shipment(id,
				new Coordinate(37.0, -122.0),
				new Coordinate(38.0, -121.0),
				"General cargo",
				BigDecimal.valueOf(10.00));
		shipment.setAssignedVehicle(vehicle(1L));
		return shipment;
	}

	private LocationLog log(Long vehicleId, String shipmentId,
						 double latitude, double longitude, Instant recordedAt) {
		Shipment shipment = shipmentId == null ? null : shipment(shipmentId);
		return new LocationLog(vehicle(vehicleId), shipment, latitude, longitude, recordedAt);
	}

	private LocationUpdateRequest request(Instant recordedAt) {
		return new LocationUpdateRequest(
				1L,
				"shipment-1",
				37.0,
				-122.0,
				recordedAt
		);
	}

	private LocationResponse point(Double latitude, Double longitude) {
		return new LocationResponse(
				null, 1L, "shipment-1",
				latitude, longitude, Instant.now(), null
		);
	}

	private void stubLocationReferences() {
		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle(1L)));
		when(shipmentRepository.findById("shipment-1")).thenReturn(Optional.of(shipment("shipment-1")));
	}

	@Test
	public void recordLocationKeepsProvidedTimestamp() {
		Instant timestamp = Instant.parse("2026-01-15T10:30:20Z");
		stubLocationReferences();
		when(repository.save(any(LocationLog.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		LocationResponse response = service.recordLocation(request(timestamp));
		ArgumentCaptor<LocationLog> captor = ArgumentCaptor.forClass(LocationLog.class);
		verify(repository).save(captor.capture());
		assertEquals(timestamp, captor.getValue().getRecordedAt());
		assertEquals(1L, captor.getValue().getVehicle().getVehicleId());
		assertEquals("shipment-1", captor.getValue().getShipment().getShipmentId());
		assertEquals(timestamp, response.recordedAt());
	}

	@Test
	public void recordLocationDefaultsMissingTimestampToNow() {
		stubLocationReferences();
		when(repository.save(any(LocationLog.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		Instant before = Instant.now();
		service.recordLocation(request(null));
		Instant after = Instant.now();
		ArgumentCaptor<LocationLog> captor = ArgumentCaptor.forClass(LocationLog.class);
		verify(repository).save(captor.capture());
		Instant recordedAt = captor.getValue().getRecordedAt();
		assertFalse(recordedAt.isBefore(before));
		assertFalse(recordedAt.isAfter(after));
	}

	@Test
	void recordLocationAllowsMissingShipment() {
		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle(1L)));
		when(repository.save(any(LocationLog.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		LocationUpdateRequest request = new LocationUpdateRequest(
				1L, null, 37.0, -122.0, null
		);
		LocationResponse response = service.recordLocation(request);

		ArgumentCaptor<LocationLog> captor = ArgumentCaptor.forClass(LocationLog.class);
		verify(repository).save(captor.capture());
		assertNull(captor.getValue().getShipment());
		assertNull(response.shipmentId());
		verifyNoInteractions(shipmentRepository);
	}

	@Test
	void recordLocationRejectsVehicleThatDoesNotMatchShipmentAssignment() {
		Vehicle otherVehicle = vehicle(2L);
		Shipment assignedToOtherVehicle = shipment("shipment-1");
		assignedToOtherVehicle.setAssignedVehicle(otherVehicle);
		when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle(1L)));
		when(shipmentRepository.findById("shipment-1"))
				.thenReturn(Optional.of(assignedToOtherVehicle));

		assertThrows(InvalidStatusException.class,
				() -> service.recordLocation(request(Instant.now())));
		verifyNoMoreInteractions(repository);
	}

	@Test
	public void getLatestReturnsLocationOrThrowsWhenMissing() {
		when(repository.findFirstByVehicle_VehicleIdOrderByRecordedAtDesc(1L))
				.thenReturn(Optional.of(log(1L, "shipment-1", 37.0, -122.0, Instant.now())));
		assertEquals(37.0, service.getLatestLocation(1L).latitude());
		when(repository.findFirstByVehicle_VehicleIdOrderByRecordedAtDesc(99L))
				.thenReturn(Optional.empty());
		assertThrows(NoSuchElementException.class,
				() -> service.getLatestLocation(99L));
	}

	@Test
	public void historyUsesSevenDayDefaultWindowAndRequestedPage() {
		var page = new PageImpl<>(List.of(
				log(1L, "shipment-1", 37.0, -122.0, Instant.now())
		));
		when(repository.findByVehicle_VehicleIdAndRecordedAtBetweenOrderByRecordedAtAsc(
				eq(1L), any(Instant.class), any(Instant.class), any(Pageable.class)
		)).thenReturn(page);

		assertEquals(1, service.getVehicleHistoryPaged(1L, null, null, 2, 5).size());

		ArgumentCaptor<Instant> times = ArgumentCaptor.forClass(Instant.class);
		ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
		verify(repository).findByVehicle_VehicleIdAndRecordedAtBetweenOrderByRecordedAtAsc(
				eq(1L), times.capture(), times.capture(), pageable.capture()
		);
		assertEquals(Duration.ofDays(7),
				Duration.between(times.getAllValues().get(0), times.getAllValues().get(1)));
		assertEquals(2, pageable.getValue().getPageNumber());
		assertEquals(5, pageable.getValue().getPageSize());
	}

	@Test
	void historyRejectsInvalidPageSizeAndDateRange() {
		Instant earlier = Instant.parse("2026-01-01T00:00:00Z");
		Instant later = Instant.parse("2026-01-02T00:00:00Z");
		assertAll(
				() -> assertThrows(IllegalArgumentException.class,
						() -> service.getVehicleHistoryPaged(1L, null, null, -1, 20)),
				() -> assertThrows(IllegalArgumentException.class,
						() -> service.getVehicleHistoryPaged(1L, null, null, 0, 0)),
				() -> assertThrows(IllegalArgumentException.class,
						() -> service.getVehicleHistoryPaged(1L, null, null, 0, 101)),
				() -> assertThrows(IllegalArgumentException.class,
						() -> service.getVehicleHistoryPaged(1L, later, earlier, 0, 20))
		);
		verifyNoMoreInteractions(repository);
	}

	@Test
	void historyThrowsWhenPageHasNoLocations() {
		when(repository.findByVehicle_VehicleIdAndRecordedAtBetweenOrderByRecordedAtAsc(
				eq(1L), any(Instant.class), any(Instant.class), any(Pageable.class)
		)).thenReturn(new PageImpl<>(List.of()));

		assertThrows(NoSuchElementException.class,
				() -> service.getVehicleHistoryPaged(1L, null, null, 0, 20));
	}

	@Test
	void shipmentRouteReturnsLocationsOrThrowsWhenMissing() {
		when(repository.findByShipment_ShipmentIdOrderByRecordedAtAsc("shipment-1"))
				.thenReturn(List.of(log(1L, "shipment-1", 37.0, -122.0, Instant.now())));
		assertEquals(1, service.getShipmentRoute("shipment-1").size());
		when(repository.findByShipment_ShipmentIdOrderByRecordedAtAsc("missing"))
				.thenReturn(List.of());
		assertThrows(NoSuchElementException.class, () -> service.getShipmentRoute("missing"));
	}

	@Test
	void distanceHandlesEmptyAndMultiPointRoutes() {
		assertEquals(0.0, service.calculateTotalDistanceKm(null));
		assertEquals(0.0, service.calculateTotalDistanceKm(List.of()));
		assertEquals(0.0, service.calculateTotalDistanceKm(List.of(point(0.0, 0.0))));

		double oneDegreeAtEquator = service.calculateTotalDistanceKm(
				List.of(point(0.0, 0.0), point(0.0, 1.0))
		);
		assertEquals(111.195, oneDegreeAtEquator, 0.001);

		double twoSegments = service.calculateTotalDistanceKm(
				List.of(point(0.0, 0.0), point(0.0, 1.0), point(0.0, 2.0))
		);
		assertEquals(222.390, twoSegments, 0.001);
	}
}

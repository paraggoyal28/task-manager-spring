package com.paragcode.taskmanager.service;

import com.paragcode.taskmanager.dto.LocationResponse;
import com.paragcode.taskmanager.dto.LocationUpdateRequest;
import com.paragcode.taskmanager.model.LocationLog;
import com.paragcode.taskmanager.repository.LocationLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class LocationServiceTest {
	@Mock
	private LocationLogRepository repository;

	@InjectMocks
	private LocationService service;

	private LocationLog log(String vehicleId, String shipmentId,
							double latitude, double longitude, Instant recordedAt) {
		return new LocationLog(vehicleId, shipmentId, latitude, longitude, recordedAt);
	}

	private LocationUpdateRequest request(Instant recordedAt) {
		return new LocationUpdateRequest(
				"truck-1",
				"shipment-1",
				37.0,
				-122.0,
				recordedAt
		);
	}

	private LocationResponse point(Double latitude, Double longitude) {
		return new LocationResponse(
				null, "truck-1", "shipment-1",
				latitude, longitude, Instant.now(), null
		);
	}

	@Test
	public void recordLocationKeepsProvidedTimestamp() {
		Instant timestamp = Instant.parse("2026-01-15T10:30:20Z");
		when(repository.save(any(LocationLog.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		LocationResponse response = service.recordLocation(request(timestamp));
		ArgumentCaptor<LocationLog> captor = ArgumentCaptor.forClass(LocationLog.class);
		verify(repository).save(captor.capture());
		assertEquals(timestamp, captor.getValue().getRecordedAt());
		assertEquals(timestamp, response.recordedAt());
 	}

	@Test
	public void recordLocationDefaultsMissingTimestampToNow() {
		Instant before = Instant.now();
		when(repository.save(any(LocationLog.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		service.recordLocation(request(null));
		Instant after = Instant.now();
		ArgumentCaptor<LocationLog> captor = ArgumentCaptor.forClass(LocationLog.class);
		verify(repository).save(captor.capture());
		Instant recordedAt = captor.getValue().getRecordedAt();
		assertFalse(recordedAt.isBefore(before));
		assertFalse(recordedAt.isAfter(after));
	}

	@Test
	public void getLatestReturnsLocationOrThrowsWhenMissing() {
		when(repository.findFirstByVehicleIdOrderByRecordedAtDesc("truck-1"))
				.thenReturn(Optional.of(log(
						"truck-1", "shipment-1", 37.0, -122.0, Instant.now()
				)));
		assertEquals(37.0, service.getLatestLocation("truck-1").latitude());
		when(repository.findFirstByVehicleIdOrderByRecordedAtDesc("missing"))
				.thenReturn(Optional.empty());
		assertThrows(NoSuchElementException.class,
				() -> service.getLatestLocation("missing"));
	}

	@Test
	public void historyUsesSevenDayDefaultWindowAndRequestedPage() {
		var page = new PageImpl<>(List.of(
				log("truck-1", "shipment-1", 37.0, -122.0, Instant.now())
		));
		when(repository.findByVehicleIdAndRecordedAtBetweenOrderByRecordedAtAsc(
				eq("truck-1"), any(Instant.class), any(Instant.class),
					any(Pageable.class)
		)).thenReturn(page);

		assertEquals(
				1,
				service.getVehicleHistoryPaged("truck-1", null, null, 2, 5).size()
		);

		ArgumentCaptor<Instant> times = ArgumentCaptor.forClass(Instant.class);
		ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
		verify(repository).findByVehicleIdAndRecordedAtBetweenOrderByRecordedAtAsc(
				eq("truck-1"), times.capture(), times.capture(), pageable.capture()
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
						() -> service.getVehicleHistoryPaged("truck-1", null, null, -1, 20)),
				() -> assertThrows(IllegalArgumentException.class,
						() -> service.getVehicleHistoryPaged("truck-1", null, null, 0, 0)),
				() -> assertThrows(IllegalArgumentException.class,
						() -> service.getVehicleHistoryPaged("truck-1", null, null, 0, 101)),
				() -> assertThrows(IllegalArgumentException.class,
						() -> service.getVehicleHistoryPaged("truck-1", later, earlier, 0, 20))

		);
		verifyNoMoreInteractions(repository);
	}

	@Test
	void historyThrowsWhenPageHasNoLocations() {
		when(repository.findByVehicleIdAndRecordedAtBetweenOrderByRecordedAtAsc(
				anyString(), any(Instant.class), any(Instant.class), any(Pageable.class)
		)).thenReturn(new PageImpl<>(List.of()));

		assertThrows(NoSuchElementException.class,
				() -> service.getVehicleHistoryPaged("truck-1", null, null, 0, 20));
	}

	@Test
	void shipmentRouteReturnsLocationsOrThrowsWhenMissing() {
		when(repository.findByShipmentIdOrderByRecordedAtAsc("shipment-1"))
				.thenReturn(List.of(log(
						"truck-1", "shipment-1", 37.0, -122.0, Instant.now()
				)));
		assertEquals(1, service.getShipmentRoute("shipment-1").size());
		when(repository.findByShipmentIdOrderByRecordedAtAsc("missing"))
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


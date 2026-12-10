package com.paragcode.taskmanager.controller;

import com.paragcode.taskmanager.dto.LocationResponse;
import com.paragcode.taskmanager.dto.LocationUpdateRequest;
import com.paragcode.taskmanager.service.LocationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentCaptor.forClass;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TelemetryController.class)
public class TelemetryControllerTest {
	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private LocationService locationService;

	private LocationResponse locationResponse() {
		return new LocationResponse(
				1L,
				42L,
				"SHIP-7",
				37.7749,
				-122.4194,
				Instant.parse("2020-01-15T10:30:00Z"),
				Instant.parse("2020-01-15T10:30:01Z")
		);
	}

	@Test
	void postLocationReturnsCreated() throws Exception {
		when(locationService.recordLocation(any())).thenReturn(locationResponse());
		mockMvc.perform(post("/api/locations")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
				  "vehicleId": 42,
					  "shipmentId": "SHIP-7",
					  "latitude": 37.7749,
                      "longitude": -122.4194,
                      "recordedAt": "2020-01-15T10:30:00Z"
					}
					"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.vehicleId").value(42))
						.andExpect(jsonPath("$.shipmentId").value("SHIP-7"));
	}

	@Test
	void postLocationWithoutShipmentIdReturnsCreated() throws Exception {
		var requestCaptor = forClass(LocationUpdateRequest.class);
		when(locationService.recordLocation(any())).thenReturn(new LocationResponse(
				2L, 42L, null, 37.7749, -122.4194,
				Instant.parse("2020-01-15T10:30:00Z"),
				Instant.parse("2020-01-15T10:30:01Z")
		));

		mockMvc.perform(post("/api/locations")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "vehicleId": 42,
					  "latitude": 37.7749,
					  "longitude": -122.4194,
					  "recordedAt": "2020-01-15T10:30:00Z"
					}
					"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.vehicleId").value(42))
				.andExpect(jsonPath("$.shipmentId").doesNotExist());

		verify(locationService).recordLocation(requestCaptor.capture());
		assertNull(requestCaptor.getValue().shipmentId());
	}

	@Test
	void postLocationWithNullShipmentIdReturnsCreated() throws Exception {
		when(locationService.recordLocation(any())).thenReturn(new LocationResponse(
				3L, 42L, null, 37.7749, -122.4194,
				Instant.parse("2020-01-15T10:30:00Z"),
				Instant.parse("2020-01-15T10:30:01Z")
		));

		mockMvc.perform(post("/api/locations")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "vehicleId": 42,
					  "shipmentId": null,
					  "latitude": 37.7749,
					  "longitude": -122.4194
					}
					"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.vehicleId").value(42))
				.andExpect(jsonPath("$.shipmentId").doesNotExist());
	}

	@Test
	void invalidCoordinatesReturnBadRequest() throws Exception {
		mockMvc.perform(post("/api/locations")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						 {
						   "vehicleId": 42,
						   "latitude": 91.0,
						   "longitude": -122.4194
						 }
						"""))
				.andExpect(status().isBadRequest());
		verifyNoInteractions(locationService);
	}

	@Test
	void malformedLocationJsonReturnsBadRequest() throws Exception {
		mockMvc.perform(post("/api/locations")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("Malformed Request"));
	}

	@Test
	void latestLocationReturnsLocationNotFound() throws Exception {
		when(locationService.getLatestLocation(42L))
				.thenReturn(locationResponse());
		when(locationService.getLatestLocation(999L))
				.thenThrow(new NoSuchElementException("No location found"));

		mockMvc.perform(get("/api/vehicles/42/latest"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.vehicleId").value(42));
		mockMvc.perform(get("/api/vehicles/999/latest"))
				.andExpect(status().isNotFound());
	}

	@Test
	void historyPassesDatesAndPagingToService() throws Exception {
		Instant from = Instant.parse("2020-01-01T00:00:00Z");
		Instant to = Instant.parse("2020-01-31T00:00:00Z");
		when(locationService.getVehicleHistoryPaged(42L, from, to, 1, 2))
				.thenReturn(List.of(locationResponse()));
		mockMvc.perform(get("/api/vehicles/42/locations")
				.param("from", from.toString())
				.param("to", to.toString())
				.param("pageNo", "1")
				.param("pageSize", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].shipmentId").value("SHIP-7"));
		verify(locationService).getVehicleHistoryPaged(42L, from, to, 1, 2);
	}

	@Test
	void historyUsesDefaultPaging() throws Exception {
		when(locationService.getVehicleHistoryPaged(42L, null, null, 0, 20))
				.thenReturn(List.of(locationResponse()));
		mockMvc.perform(get("/api/vehicles/42/locations"))
				.andExpect(status().isOk());
		verify(locationService).getVehicleHistoryPaged(42L, null, null, 0,  20);
	}

	@Test
	void historyRejectsOutOfRangePagingParameters() throws Exception {
		mockMvc.perform(get("/api/vehicles/42/locations")
				.param("pageNo", "-1"))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/vehicles/42/locations")
				.param("pageSize", "101"))
				.andExpect(status().isBadRequest());
		verifyNoInteractions(locationService);
	}

	@Test
	void shipmentRouteReturnsLocationNotFound() throws Exception {
		when(locationService.getShipmentRoute("SHIP-7"))
				.thenReturn(List.of(locationResponse()));
		when(locationService.getShipmentRoute("missing"))
				.thenThrow(new NoSuchElementException("No location logs found"));
		mockMvc.perform(get("/api/shipments/SHIP-7/locations"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].vehicleId").value(42));
		mockMvc.perform(get("/api/shipments/missing/locations"))
				.andExpect(status().isNotFound());
	}

	@Test
	void shipmentDistanceReturnsCalculatedDistance() throws Exception {
		List<LocationResponse> route = List.of(locationResponse(), new LocationResponse(
				2L,
				42L,
				"SHIP-7",
				37.8044,
				-122.2712,
				Instant.parse("2020-01-15T10:40:00Z"),
				Instant.parse("2020-01-15T10:40:01Z")
		));
		when(locationService.getShipmentRoute("SHIP-7")).thenReturn(route);
		when(locationService.calculateTotalDistanceKm(route)).thenReturn(13.25);

		mockMvc.perform(get("/api/shipments/SHIP-7/distance"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shipmentId").value("SHIP-7"))
				.andExpect(jsonPath("$.distanceKm").value(13.25));

		verify(locationService).getShipmentRoute("SHIP-7");
		verify(locationService).calculateTotalDistanceKm(route);
	}

	@Test
	void shipmentDistanceReturnsNotFoundWhenRouteDoesNotExist() throws Exception {
		when(locationService.getShipmentRoute("missing"))
				.thenThrow(new NoSuchElementException("No location logs found"));

		mockMvc.perform(get("/api/shipments/missing/distance"))
				.andExpect(status().isNotFound());
	}
}

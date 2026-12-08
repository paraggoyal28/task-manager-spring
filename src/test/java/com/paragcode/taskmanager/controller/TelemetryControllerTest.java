package com.paragcode.taskmanager.controller;

import com.paragcode.taskmanager.dto.LocationResponse;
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
				"TRK-42",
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
					  "vehicleId": "TRK-42",
					  "shipmentId": "SHIP-7",
					  "latitude": 37.7749,
                      "longitude": -122.4194,
                      "recordedAt": "2020-01-15T10:30:00Z"
					}
					"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.vehicleId").value("TRK-42"))
						.andExpect(jsonPath("$.shipmentId").value("SHIP-7"));
	}

	@Test
	void invalidCoordinatesReturnBadRequest() throws Exception {
		mockMvc.perform(post("/api/locations")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						 {
						   "vehicleId": "TRK-42",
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
		when(locationService.getLatestLocation("TRK-42"))
				.thenReturn(locationResponse());
		when(locationService.getLatestLocation("missing"))
				.thenThrow(new NoSuchElementException("No location found"));

		mockMvc.perform(get("/api/vehicles/TRK-42/latest"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.vehicleId").value("TRK-42"));
		mockMvc.perform(get("/api/vehicles/missing/latest"))
				.andExpect(status().isNotFound());
	}

	@Test
	void historyPassesDatesAndPagingToService() throws Exception {
		Instant from = Instant.parse("2020-01-01T00:00:00Z");
		Instant to = Instant.parse("2020-01-31T00:00:00Z");
		when(locationService.getVehicleHistoryPaged("TRK-42", from, to, 1, 2))
				.thenReturn(List.of(locationResponse()));
		mockMvc.perform(get("/api/vehicles/TRK-42/locations")
				.param("from", from.toString())
				.param("to", to.toString())
				.param("pageNo", "1")
				.param("pageSize", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].shipmentId").value("SHIP-7"));
		verify(locationService).getVehicleHistoryPaged("TRK-42", from, to, 1, 2);
	}

	@Test
	void historyUsesDefaultPaging() throws Exception {
		when(locationService.getVehicleHistoryPaged("TRK-42", null, null, 0, 20))
				.thenReturn(List.of(locationResponse()));
		mockMvc.perform(get("/api/vehicles/TRK-42/locations"))
				.andExpect(status().isOk());
		verify(locationService).getVehicleHistoryPaged("TRK-42", null, null, 0,  20);
	}

	@Test
	void historyRejectsOutOfRangePagingParameters() throws Exception {
		mockMvc.perform(get("/api/vehicles/TRK-42/locations")
				.param("pageNo", "-1"))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/vehicles/TRK-42/locations")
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
				.andExpect(jsonPath("$[0].vehicleId").value("TRK-42"));
		mockMvc.perform(get("/api/shipments/missing/locations"))
				.andExpect(status().isNotFound());
	}
}

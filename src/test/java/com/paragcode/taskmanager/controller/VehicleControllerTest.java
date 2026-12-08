package com.paragcode.taskmanager.controller;


import com.paragcode.taskmanager.error.DuplicateRegistrationNumberException;
import com.paragcode.taskmanager.model.Vehicle;
import com.paragcode.taskmanager.model.VehicleStatus;
import com.paragcode.taskmanager.service.VehicleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.NoSuchElementException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VehicleController.class)
public class VehicleControllerTest {
	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private VehicleService vehicleService;

	private Vehicle vehicle() {
		var vehicle = new Vehicle();
		vehicle.setVehicleId(1L);
		vehicle.setRegistrationNumber("TRK-42");
		vehicle.setModel("Box Truck");
		vehicle.setCapacity(10);
		vehicle.setStatus(VehicleStatus.ACTIVE);
		return vehicle;
	}

	private String validJson() {
		return """
			{
				"registrationNumber": "TRK-42",
				"model": "Box Truck",
				"capacity": 10,
				"status": "ACTIVE"
			}
		""";
	}

	@Test
	void getVehicleReturnsVehicle() throws Exception {
		when(vehicleService.getVehicleById(1L)).thenReturn(vehicle());

		mockMvc.perform(get("/api/vehicles/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.registrationNumber").value("TRK-42"));
	}

	@Test
	void createVehicleReturnsVehicle() throws Exception {
		when(vehicleService.registerVehicle(any())).thenReturn(vehicle());

		mockMvc.perform(post("/api/vehicles")
				.contentType(MediaType.APPLICATION_JSON)
				.content(validJson()))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.vehicleId").value(1))
				.andExpect(jsonPath("$.status").value("ACTIVE"));
	}

	@Test
	void listVehiclesPassesFiltersAndPagingToService() throws Exception {
		when(vehicleService.getAllVehicles(1, 10, VehicleStatus.ACTIVE, "Truck", "TRK"))
				.thenReturn(Page.empty(PageRequest.of(1, 10)));
		mockMvc.perform(get("/api/vehicles")
				.param("page", "1")
				.param("size", "10")
				.param("status", "ACTIVE")
				.param("model", "Truck")
				.param("registrationNumber", "TRK"))
				.andExpect(status().isOk());
		verify(vehicleService).getAllVehicles(1, 10, VehicleStatus.ACTIVE, "Truck", "TRK");
	}

	@Test
	void updateVehicleReturnsUpdatedVehicle() throws Exception {
		when(vehicleService.updateVehicle(eq(1L), any())).thenReturn(vehicle());

		mockMvc.perform(put("/api/vehicles/1")
				.contentType(MediaType.APPLICATION_JSON)
				.content(validJson()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.registrationNumber").value("TRK-42"));
	}

	@Test
	void invalidUpdateReturnsBadRequestWithoutCallingService() throws Exception {
		mockMvc.perform(put("/api/vehicles/1")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "registrationNumber": "",
					  "model": "",
					  "capacity": 0,
					  "status": null
					}
					"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.registrationNumber").exists());
		verifyNoInteractions(vehicleService);
	}

	@Test
	void missingVehicleReturnsNotFound() throws Exception {
		when(vehicleService.getVehicleById(99L))
				.thenThrow(new NoSuchElementException("Vehicle not found"));
		mockMvc.perform(get("/api/vehicles/99"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Vehicle not found"));
	}

	@Test
	void duplicateRegistrationReturnsConflict() throws Exception {
		when(vehicleService.registerVehicle(any()))
				.thenThrow(new DuplicateRegistrationNumberException("Already registered"));
		mockMvc.perform(post("/api/vehicles")
				.contentType(MediaType.APPLICATION_JSON)
				.content(validJson()))
				.andExpect(status().isConflict());
	}
}

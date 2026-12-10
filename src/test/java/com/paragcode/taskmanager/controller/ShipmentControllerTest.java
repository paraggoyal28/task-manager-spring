package com.paragcode.taskmanager.controller;

import com.paragcode.taskmanager.dto.ShipmentResponse;
import com.paragcode.taskmanager.dto.ShipmentRequest;
import com.paragcode.taskmanager.error.InvalidStatusException;
import com.paragcode.taskmanager.error.NoSuitableVehicleException;
import com.paragcode.taskmanager.model.Coordinate;
import com.paragcode.taskmanager.model.Shipment;
import com.paragcode.taskmanager.model.ShipmentStatus;
import com.paragcode.taskmanager.model.Vehicle;
import com.paragcode.taskmanager.service.ShipmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentCaptor.forClass;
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

@WebMvcTest(ShipmentController.class)
public class ShipmentControllerTest {
  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private ShipmentService shipmentService;

  private final String shipmentId = UUID.randomUUID().toString();

  private final Shipment shipment = new Shipment(
		  shipmentId,
		  new Coordinate(12.0, 23.0),
		  new Coordinate(34.0, 45.0),
		  "Electronics",
		  BigDecimal.valueOf(49)
  );

  private Shipment shipment() {
    return shipment;
  }

  private String validJson() {
    return """
			{
				"pickupLatitude": 12.0,
				"pickupLongitude": 23.0,
				"dropoffLatitude": 34.0,
				"dropoffLongitude": 45.0,
				"cargoDescription": "Electronics",
				"weightKg": 49
			}
		""";
  }

  @Test
  void getShipmentReturnsShipment() throws Exception {
    when(shipmentService.getShipmentById(shipmentId)).thenReturn(ShipmentResponse.fromEntity(shipment()));

    mockMvc.perform(get("/api/shipments/" + shipmentId))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.cargoDescription").value("Electronics"))
			.andExpect(jsonPath("$.weightKg").value(49));
  }

  @Test
  void createShipmentReturnsShipment() throws Exception {
    when(shipmentService.addShipment(any())).thenReturn(ShipmentResponse.fromEntity(shipment()));

    mockMvc.perform(post("/api/shipments")
        .contentType(MediaType.APPLICATION_JSON)
        .content(validJson()))
      .andExpect(status().isCreated())
      .andExpect(jsonPath("$.shipmentId").value(shipmentId))
      .andExpect(jsonPath("$.status").value("CREATED"));
  }

  @Test
  void createShipmentRejectsInvalidCoordinatesCargoAndWeight() throws Exception {
    String invalidJson = validJson()
      .replace("\"pickupLatitude\": 12.0", "\"pickupLatitude\": 91.0")
      .replace("\"cargoDescription\": \"Electronics\"", "\"cargoDescription\": \" \"")
      .replace("\"weightKg\": 49", "\"weightKg\": 0");

    mockMvc.perform(post("/api/shipments")
        .contentType(MediaType.APPLICATION_JSON)
        .content(invalidJson))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.errors.pickupLatitude").exists())
      .andExpect(jsonPath("$.errors.cargoDescription").exists())
      .andExpect(jsonPath("$.errors.weightKg").exists());

    verifyNoInteractions(shipmentService);
  }

  @Test
  void assignShipmentReturnsAssignedVehicle() throws Exception {
    Vehicle assignedVehicle = new Vehicle();
    assignedVehicle.setVehicleId(42L);
    Shipment assignedShipment = new Shipment(
        shipmentId,
        new Coordinate(12.0, 23.0),
        new Coordinate(34.0, 45.0),
        "Electronics",
        BigDecimal.valueOf(49),
        assignedVehicle
    );
    when(shipmentService.assignToNearestVehicle(shipmentId))
        .thenReturn(ShipmentResponse.fromEntity(assignedShipment));

    mockMvc.perform(post("/api/shipments/" + shipmentId + "/assign"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.shipmentId").value(shipmentId))
        .andExpect(jsonPath("$.assignedVehicleId").value(42));

    verify(shipmentService).assignToNearestVehicle(shipmentId);
  }

  @Test
  void assignShipmentReturnsConflictWhenNoVehicleIsSuitable() throws Exception {
    when(shipmentService.assignToNearestVehicle(shipmentId))
        .thenThrow(new NoSuitableVehicleException("No eligible vehicle found"));

    mockMvc.perform(post("/api/shipments/" + shipmentId + "/assign"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message").value("No eligible vehicle found"));
  }

  @Test
  void listShipmentsPassesFiltersAndPagingToService() throws Exception {
    when(shipmentService.getAllShipments(1, 10, ShipmentStatus.CREATED))
      .thenReturn(List.of(ShipmentResponse.fromEntity(shipment())));
    mockMvc.perform(get("/api/shipments")
        .param("page", "1")
        .param("size", "10")
        .param("status", "CREATED"))
      .andExpect(status().isOk());
    verify(shipmentService).getAllShipments(1, 10, ShipmentStatus.CREATED);
  }

  @Test
  void updateShipmentReturnsUpdatedShipment() throws Exception {
    var requestCaptor = forClass(ShipmentRequest.class);
    Shipment updatedShipment = new Shipment(
      shipmentId,
      new Coordinate(12.0, 23.0),
      new Coordinate(34.0, 45.0),
      "Grocery",
      BigDecimal.valueOf(49)
    );
    when(shipmentService.updateShipment(eq(shipmentId), any())).thenReturn(ShipmentResponse.fromEntity(updatedShipment));

    mockMvc.perform(put("/api/shipments/" + shipmentId)
        .contentType(MediaType.APPLICATION_JSON)
        .content(validJson()))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.cargoDescription").value("Grocery"));

    verify(shipmentService).updateShipment(eq(shipmentId), requestCaptor.capture());
    ShipmentRequest request = requestCaptor.getValue();
    assertEquals(12.0, request.pickupLatitude());
    assertEquals(23.0, request.pickupLongitude());
    assertEquals(34.0, request.dropoffLatitude());
    assertEquals(45.0, request.dropoffLongitude());
  }

  @Test
  void updateShipmentRejectsInvalidCoordinates() throws Exception {
    String invalidJson = validJson()
      .replace("\"dropoffLongitude\": 45.0", "\"dropoffLongitude\": 181.0");

    mockMvc.perform(put("/api/shipments/" + shipmentId)
        .contentType(MediaType.APPLICATION_JSON)
        .content(invalidJson))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.errors.dropoffLongitude").exists());

    verifyNoInteractions(shipmentService);
  }


  @Test
  void updateShipmentStatusInvalidStatus() throws Exception {
    when(shipmentService.updateShipmentStatus(shipmentId, ShipmentStatus.IN_TRANSIT))
      .thenThrow(new InvalidStatusException("Invalid status exception"));
    mockMvc.perform(put("/api/shipments/"+shipmentId + "/status?status=IN_TRANSIT"))
      .andExpect(status().isConflict())
      .andExpect(jsonPath("$.message").value("Invalid status exception"));
  }

	@Test
	void updateShipmentStatusSuccess() throws Exception {
		when(shipmentService.updateShipmentStatus(shipmentId, ShipmentStatus.IN_TRANSIT))
				.thenReturn(ShipmentResponse.fromEntity(shipment));
		mockMvc.perform(put("/api/shipments/"+shipmentId + "/status?status=IN_TRANSIT"))
				.andExpect(status().isOk());
	}
}

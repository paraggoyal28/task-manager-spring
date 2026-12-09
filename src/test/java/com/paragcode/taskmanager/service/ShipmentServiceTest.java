package com.paragcode.taskmanager.service;

import com.paragcode.taskmanager.dto.ShipmentRequest;
import com.paragcode.taskmanager.dto.ShipmentResponse;
import com.paragcode.taskmanager.error.InvalidStatusException;
import com.paragcode.taskmanager.model.Coordinate;
import com.paragcode.taskmanager.model.Shipment;
import com.paragcode.taskmanager.model.ShipmentStatus;
import com.paragcode.taskmanager.repository.ShipmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ShipmentServiceTest {
  @Mock
  private ShipmentRepository shipmentRepository;

  @InjectMocks
  private ShipmentService shipmentService;

  private String shipmentId = UUID.randomUUID().toString();

  private final Shipment shipment = new Shipment(
					shipmentId,
					new Coordinate(37.7749,
						-122.4194),
					new Coordinate(34.0522,
						-118.2437),
						"Electronics",
		  BigDecimal.valueOf(250.23));

  private final ShipmentRequest shipmentRequest =  new ShipmentRequest(
		  37.7749,
		  -122.4194,
		  34.0522,
		  -118.2437,
		  "Electronics",
		  BigDecimal.valueOf(250.23)
  );

  private final ShipmentRequest updatedShipmentRequest =  new ShipmentRequest(
    38.7749,
    -121.4194,
    38.0522,
    -112.2437,
    "Grocery",
    BigDecimal.valueOf(189)
  );

  private final Shipment updatedShipment =
      new Shipment(shipmentId, new Coordinate(38.7749, -121.4194),
			  new Coordinate(38.0522, -112.2437), "Grocery", BigDecimal.valueOf(189));

  private ShipmentRequest shipmentRequest() {
    return shipmentRequest;
  }

  private Shipment validShipment() {
    return shipment;
  }



  @Test
  public void addShipmentSuccess() {
    when(shipmentRepository.save(any(Shipment.class)))
      .thenAnswer(invocation -> invocation.getArgument(0));
    ShipmentResponse saved = shipmentService.addShipment(shipmentRequest());
    assertEquals("Electronics", saved.cargoDescription());
    assertEquals(BigDecimal.valueOf(250.23), saved.weightKg());
    assertEquals(37.7749, saved.pickupLatitude());
    assertEquals(-122.4194, saved.pickupLongitude());
    assertEquals(34.0522, saved.dropoffLatitude());
    assertEquals(-118.2437, saved.dropoffLongitude());
    assertEquals(ShipmentStatus.CREATED, saved.status());
  }

  @Test
  public void getShipmentByIdReturnsShipment() {
    when(shipmentRepository.findById(shipmentId)).thenReturn(Optional.of(shipment));
    assertEquals(ShipmentResponse.fromEntity(shipment), shipmentService.getShipmentById(shipmentId));
  }

  @Test
  public void getShipmentByIdThrowsWhenShipmentIsMissing() {
    when(shipmentRepository.findById(shipmentId)).thenReturn(Optional.empty());
    assertThrows(NoSuchElementException.class, () -> shipmentService.getShipmentById(shipmentId));
  }

  @Test
  public void getAllShipmentsPassesFiltersAndPageToRepository() {
    Page<Shipment> expected = new PageImpl<>(List.of(shipment));
    var pageable = PageRequest.of(0, 10);

    when(shipmentRepository.search(ShipmentStatus.CREATED,
			pageable)).thenReturn(expected);
    List<ShipmentResponse> result = shipmentService.getAllShipments(0, 10, ShipmentStatus.CREATED);
    assertEquals(1, result.size());
    verify(shipmentRepository).search(ShipmentStatus.CREATED, pageable);
  }

  @Test
  void rejectsInvalidPageSizeAndPageNumber() {
    assertAll(
      () -> assertThrows(IllegalArgumentException.class,
        () -> shipmentService.getAllShipments(1, 0, ShipmentStatus.CREATED)),
      () -> assertThrows(IllegalArgumentException.class,
        () -> shipmentService.getAllShipments(-1, 12, ShipmentStatus.CREATED)),
      () -> assertThrows(IllegalArgumentException.class,
        () -> shipmentService.getAllShipments(4, 101, ShipmentStatus.CREATED))
    );
    verifyNoMoreInteractions(shipmentRepository);
  }

  @Test
  public void updateThrowsShipmentNotFoundException() {
    when(shipmentRepository.findById(shipmentId)).thenReturn(Optional.empty());

    assertThrows(NoSuchElementException.class, () -> shipmentService.updateShipment(shipmentId, shipmentRequest()));
    verify(shipmentRepository, never()).save(any(Shipment.class));
  }

  @Test
  public void updateThrowsInvalidStateException() {
    Shipment shipment = validShipment();
    shipment.setStatus(ShipmentStatus.DELIVERED);
    when(shipmentRepository.findById(shipmentId)).thenReturn(Optional.of(shipment));
    assertThrows(InvalidStatusException.class, () -> shipmentService.updateShipment(shipmentId, shipmentRequest()));
    verify(shipmentRepository, never()).save(any(Shipment.class));
  }

  @Test
  public void updateSavesWhenStatusIsCreated() {
    when(shipmentRepository.findById(shipmentId)).thenReturn(Optional.of(validShipment()));
    when(shipmentRepository.save(any(Shipment.class))).thenAnswer(invocation -> invocation.getArgument(0));
    ShipmentResponse updated = shipmentService.updateShipment(shipmentId, updatedShipmentRequest);
    assertEquals(BigDecimal.valueOf(189), updated.weightKg());
    assertEquals("Grocery", updated.cargoDescription());
    assertEquals(ShipmentStatus.CREATED, updated.status());
    assertEquals(shipmentId, updated.shipmentId());
    assertEquals(38.7749, updated.pickupLatitude());
    assertEquals(-121.4194, updated.pickupLongitude());
    assertEquals(38.0522, updated.dropoffLatitude());
    assertEquals(-112.2437, updated.dropoffLongitude());
  }

  @Test
  public void updateStatusThrowsShipmentNotFoundException() {
    when(shipmentRepository.findById(shipmentId)).thenReturn(Optional.empty());

    assertThrows(NoSuchElementException.class, () -> shipmentService.updateShipmentStatus(shipmentId,
      ShipmentStatus.CREATED));
    verify(shipmentRepository, never()).save(any(Shipment.class));
  }

  @Test
  public void updateStatusThrowsInvalidStateException() {
    when(shipmentRepository.findById(shipmentId)).thenReturn(Optional.of(shipment));

    assertThrows(InvalidStatusException.class, () -> shipmentService.updateShipmentStatus(shipmentId,
      ShipmentStatus.DELIVERED));
    verify(shipmentRepository, never()).save(any(Shipment.class));
  }

  @Test
  public void updateStatusUpdatesShipmentWhenCreatedToInTransitPassed() {
    when(shipmentRepository.findById(shipmentId)).thenReturn(Optional.of(shipment));
    when(shipmentRepository.save(any(Shipment.class))).thenReturn(shipment);

    ShipmentResponse updated = shipmentService.updateShipmentStatus(shipmentId, ShipmentStatus.IN_TRANSIT);
    assertEquals(BigDecimal.valueOf(250.23), updated.weightKg());
    assertEquals("Electronics", updated.cargoDescription());
    assertEquals(ShipmentStatus.IN_TRANSIT, updated.status());
    assertEquals(shipmentId, updated.shipmentId());
  }

  @Test
  public void updateStatusUpdatesShipmentWhenInTransitToDeliveredPassed() {
    Shipment myShipment = validShipment();
    myShipment.setStatus(ShipmentStatus.IN_TRANSIT);
    when(shipmentRepository.findById(shipmentId)).thenReturn(Optional.of(myShipment));
    when(shipmentRepository.save(any(Shipment.class))).thenReturn(myShipment);
    ShipmentResponse updated = shipmentService.updateShipmentStatus(shipmentId,
      ShipmentStatus.DELIVERED);
    assertEquals(BigDecimal.valueOf(250.23), updated.weightKg());
    assertEquals("Electronics", updated.cargoDescription());
    assertEquals(ShipmentStatus.DELIVERED, updated.status());
    assertEquals(shipmentId, updated.shipmentId());
  }
}

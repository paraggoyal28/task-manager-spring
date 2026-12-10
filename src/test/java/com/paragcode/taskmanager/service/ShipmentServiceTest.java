package com.paragcode.taskmanager.service;

import com.paragcode.taskmanager.dto.ShipmentRequest;
import com.paragcode.taskmanager.dto.ShipmentResponse;
import com.paragcode.taskmanager.error.InvalidStatusException;
import com.paragcode.taskmanager.error.NoSuitableVehicleException;
import com.paragcode.taskmanager.model.Coordinate;
import com.paragcode.taskmanager.model.LocationLog;
import com.paragcode.taskmanager.model.Shipment;
import com.paragcode.taskmanager.model.ShipmentStatus;
import com.paragcode.taskmanager.model.Vehicle;
import com.paragcode.taskmanager.model.VehicleStatus;
import com.paragcode.taskmanager.repository.LocationLogRepository;
import com.paragcode.taskmanager.repository.ShipmentRepository;
import com.paragcode.taskmanager.repository.VehicleRepository;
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
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ShipmentServiceTest {
  @Mock
  private ShipmentRepository shipmentRepository;

  @Mock
  private VehicleRepository vehicleRepository;

  @Mock
  private LocationLogRepository locationLogRepository;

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

  private Vehicle vehicle(long id, int capacity) {
    Vehicle vehicle = new Vehicle();
    vehicle.setVehicleId(id);
    vehicle.setCapacity(capacity);
    vehicle.setStatus(VehicleStatus.IDLE);
    return vehicle;
  }

  private LocationLog locationLog(Vehicle vehicle, double latitude, double longitude) {
    return new LocationLog(vehicle, null, latitude, longitude, java.time.Instant.now());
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
  void assignmentSelectsNearestAvailableVehicleWithEnoughCapacity() {
    Vehicle nearest = vehicle(101L, 500);
    Vehicle farther = vehicle(102L, 1000);
    Vehicle busy = vehicle(103L, 1000);
    Vehicle withoutLocation = vehicle(104L, 1000);
    Vehicle tooSmall = vehicle(105L, 100);

    when(shipmentRepository.findByIdForUpdate(shipmentId)).thenReturn(Optional.of(shipment));
    when(vehicleRepository.findAllByStatusForUpdate(VehicleStatus.IDLE))
        .thenReturn(List.of(farther, busy, withoutLocation, tooSmall, nearest));
    when(shipmentRepository.existsByAssignedVehicle_VehicleIdAndStatusIn(anyLong(), anyList()))
        .thenAnswer(invocation -> invocation.<Long>getArgument(0) == 103L);
    when(locationLogRepository.findFirstByVehicle_VehicleIdOrderByRecordedAtDesc(101L))
        .thenReturn(Optional.of(locationLog(nearest, 37.78, -122.42)));
    when(locationLogRepository.findFirstByVehicle_VehicleIdOrderByRecordedAtDesc(102L))
        .thenReturn(Optional.of(locationLog(farther, 34.05, -118.24)));
    when(locationLogRepository.findFirstByVehicle_VehicleIdOrderByRecordedAtDesc(104L))
        .thenReturn(Optional.empty());
    when(shipmentRepository.save(any(Shipment.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    ShipmentResponse assigned = shipmentService.assignToNearestVehicle(shipmentId);

    assertEquals(101L, assigned.assignedVehicleId());
    verify(shipmentRepository).save(shipment);
  }

  @Test
  void assignmentFailsWhenNoActiveVehicleCanCarryShipment() {
    when(shipmentRepository.findByIdForUpdate(shipmentId)).thenReturn(Optional.of(shipment));
    when(vehicleRepository.findAllByStatusForUpdate(VehicleStatus.IDLE))
        .thenReturn(List.of(vehicle(101L, 100)));

    assertThrows(NoSuitableVehicleException.class,
        () -> shipmentService.assignToNearestVehicle(shipmentId));
    verify(shipmentRepository, never()).save(any(Shipment.class));
  }

  @Test
  void assignmentRejectsShipmentThatIsNotCreatedOrAlreadyAssigned() {
    Shipment inTransit = validShipment();
    inTransit.setStatus(ShipmentStatus.IN_TRANSIT);
    when(shipmentRepository.findByIdForUpdate(shipmentId)).thenReturn(Optional.of(inTransit));
    assertThrows(InvalidStatusException.class,
        () -> shipmentService.assignToNearestVehicle(shipmentId));

    Shipment alreadyAssigned = validShipment();
    alreadyAssigned.setStatus(ShipmentStatus.CREATED);
    alreadyAssigned.setAssignedVehicle(vehicle(101L, 500));
    when(shipmentRepository.findByIdForUpdate("assigned-shipment"))
        .thenReturn(Optional.of(alreadyAssigned));
    assertThrows(InvalidStatusException.class,
        () -> shipmentService.assignToNearestVehicle("assigned-shipment"));

    verifyNoMoreInteractions(vehicleRepository);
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
    when(shipmentRepository.findByIdForUpdate(shipmentId)).thenReturn(Optional.empty());

    assertThrows(NoSuchElementException.class, () -> shipmentService.updateShipment(shipmentId, shipmentRequest()));
    verify(shipmentRepository, never()).save(any(Shipment.class));
  }

  @Test
  public void updateThrowsInvalidStateException() {
    Shipment shipment = validShipment();
    shipment.setStatus(ShipmentStatus.DELIVERED);
    when(shipmentRepository.findByIdForUpdate(shipmentId)).thenReturn(Optional.of(shipment));
    assertThrows(InvalidStatusException.class, () -> shipmentService.updateShipment(shipmentId, shipmentRequest()));
    verify(shipmentRepository, never()).save(any(Shipment.class));
  }

  @Test
  public void updateSavesWhenStatusIsCreated() {
    when(shipmentRepository.findByIdForUpdate(shipmentId)).thenReturn(Optional.of(validShipment()));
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
  void updateRejectsShipmentThatAlreadyHasAVehicle() {
    Shipment assigned = validShipment();
    assigned.setAssignedVehicle(vehicle(101L, 500));
    when(shipmentRepository.findByIdForUpdate(shipmentId)).thenReturn(Optional.of(assigned));

    assertThrows(InvalidStatusException.class,
        () -> shipmentService.updateShipment(shipmentId, shipmentRequest()));
    verify(shipmentRepository, never()).save(any(Shipment.class));
  }

  @Test
  public void updateStatusThrowsShipmentNotFoundException() {
    when(shipmentRepository.findByIdForUpdate(shipmentId)).thenReturn(Optional.empty());

    assertThrows(NoSuchElementException.class, () -> shipmentService.updateShipmentStatus(shipmentId,
      ShipmentStatus.CREATED));
    verify(shipmentRepository, never()).save(any(Shipment.class));
  }

  @Test
  public void updateStatusThrowsInvalidStateException() {
    when(shipmentRepository.findByIdForUpdate(shipmentId)).thenReturn(Optional.of(shipment));

    assertThrows(InvalidStatusException.class, () -> shipmentService.updateShipmentStatus(shipmentId,
      ShipmentStatus.DELIVERED));
    verify(shipmentRepository, never()).save(any(Shipment.class));
  }

  @Test
  public void updateStatusUpdatesShipmentWhenCreatedToInTransitPassed() {
    Shipment assigned = validShipment();
    assigned.setAssignedVehicle(vehicle(101L, 500));
    when(shipmentRepository.findByIdForUpdate(shipmentId)).thenReturn(Optional.of(assigned));
    assertThrows(InvalidStatusException.class,
            () -> shipmentService.updateShipmentStatus(shipmentId, ShipmentStatus.IN_TRANSIT));
  }

  @Test
  public void updateStatusUpdatesShipmentWhenInTransitToDeliveredPassed() {
    Shipment myShipment = validShipment();
    myShipment.setAssignedVehicle(vehicle(101L, 500));
    myShipment.setStatus(ShipmentStatus.IN_TRANSIT);
    myShipment.getAssignedVehicle().setStatus(VehicleStatus.ASSIGNED);
    when(shipmentRepository.findByIdForUpdate(shipmentId)).thenReturn(Optional.of(myShipment));
    when(shipmentRepository.save(any(Shipment.class))).thenReturn(myShipment);

    ShipmentResponse updated = shipmentService.updateShipmentStatus(shipmentId,
      ShipmentStatus.DELIVERED);
    assertEquals(BigDecimal.valueOf(250.23), updated.weightKg());
    assertEquals("Electronics", updated.cargoDescription());
    assertEquals(ShipmentStatus.DELIVERED, updated.status());
    assertEquals(shipmentId, updated.shipmentId());
  }

  @Test
  void updateStatusRejectsEnteringTransitWithoutAssignment() {
    when(shipmentRepository.findByIdForUpdate(shipmentId)).thenReturn(Optional.of(validShipment()));

    assertThrows(InvalidStatusException.class,
        () -> shipmentService.updateShipmentStatus(shipmentId, ShipmentStatus.IN_TRANSIT));
    verify(shipmentRepository, never()).save(any(Shipment.class));
  }
}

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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;


@Service
public class ShipmentService {

  private final ShipmentRepository shipmentRepository;
  private final VehicleRepository vehicleRepository;
  private final LocationLogRepository locationLogRepository;
  private static final int MAX_PAGE_SIZE = 100;
  private static final List<ShipmentStatus> VEHICLE_BUSY_SHIPMENT_STATUSES =
      List.of(ShipmentStatus.CREATED, ShipmentStatus.IN_TRANSIT);

  @Autowired
  public ShipmentService(ShipmentRepository shipmentRepository,
                         VehicleRepository vehicleRepository,
                         LocationLogRepository locationLogRepository) {
    this.shipmentRepository = shipmentRepository;
    this.vehicleRepository = vehicleRepository;
    this.locationLogRepository = locationLogRepository;
  }

  public ShipmentResponse addShipment(ShipmentRequest shipmentRequest) {
    String shipmentId = UUID.randomUUID().toString();

    Shipment shipment = new Shipment(
      shipmentId,
      new Coordinate(shipmentRequest.pickupLatitude(), shipmentRequest.pickupLongitude()),
      new Coordinate(shipmentRequest.dropoffLatitude(), shipmentRequest.dropoffLongitude()),
      shipmentRequest.cargoDescription(),
      shipmentRequest.weightKg()
    );

    return ShipmentResponse.fromEntity(shipmentRepository.save(shipment));
  }

  public ShipmentResponse getShipmentById(String id) {
    return ShipmentResponse.fromEntity(this.shipmentRepository
      .findById(id)
      .orElseThrow(() -> new NoSuchElementException("Shipment with id: " + id + " not found")));
  }

  public List<ShipmentResponse> getAllShipments(int page,
               int size,
               ShipmentStatus status) {
    if (page < 0) {
      throw new IllegalArgumentException("'page' must be 0 or greater");
    }

    if (size < 1 || size > MAX_PAGE_SIZE) {
      throw new IllegalArgumentException("'size' must be between 1 and  " + MAX_PAGE_SIZE);
    }

    Page<Shipment> shipments = this.shipmentRepository.search(
      status,
      Pageable.ofSize(size).withPage(page));

    return shipments.stream().map(ShipmentResponse::fromEntity).toList();
  }

  @Transactional(isolation = Isolation.READ_COMMITTED)
  public ShipmentResponse assignToNearestVehicle(String shipmentId) {
    Shipment shipment = shipmentRepository.findByIdForUpdate(shipmentId)
        .orElseThrow(() -> new NoSuchElementException(
            "Shipment with id " + shipmentId + " not found"));

    if (shipment.getStatus() != ShipmentStatus.CREATED) {
      throw new InvalidStatusException("Only CREATED shipments can be assigned");
    }
    if (shipment.getAssignedVehicle() != null) {
      throw new InvalidStatusException("Shipment already has an assigned vehicle");
    }

    Vehicle closestVehicle = null;
    double shortestDistanceKm = Double.POSITIVE_INFINITY;
    Coordinate pickup = shipment.getPickup();
    BigDecimal shipmentWeight = shipment.getWeightKg();

    // Locking active vehicles serializes assignments so the same vehicle is not
    // selected concurrently by two shipment assignment requests.
    for (Vehicle vehicle : vehicleRepository.findAllByStatusForUpdate(VehicleStatus.IDLE)) {
      if (BigDecimal.valueOf(vehicle.getCapacity()).compareTo(shipmentWeight) < 0) {
        continue;
      }
      if (shipmentRepository.existsByAssignedVehicle_VehicleIdAndStatusIn(
          vehicle.getVehicleId(), VEHICLE_BUSY_SHIPMENT_STATUSES)) {
        continue;
      }

      Optional<LocationLog> latestLocation =
          locationLogRepository.findFirstByVehicle_VehicleIdOrderByRecordedAtDesc(
              vehicle.getVehicleId());
      if (latestLocation.isEmpty()) {
        continue;
      }

      LocationLog location = latestLocation.get();
      double distanceKm = GeoDistanceCalculator.distanceKm(
          location.getLatitude(),
          location.getLongitude(),
          pickup.getLatitude(),
          pickup.getLongitude());
      if (distanceKm < shortestDistanceKm) {
        shortestDistanceKm = distanceKm;
        closestVehicle = vehicle;
      }
    }

    if (closestVehicle == null) {
      throw new NoSuitableVehicleException(
          "No active, available vehicle with enough capacity and a recorded location was found");
    }

    shipment.setAssignedVehicle(closestVehicle);
    closestVehicle.setStatus(VehicleStatus.ASSIGNED);
    vehicleRepository.save(closestVehicle);
    return ShipmentResponse.fromEntity(shipmentRepository.save(shipment));
  }

  @Transactional
  public ShipmentResponse updateShipment(String shipmentId, ShipmentRequest shipmentRequest) {
    Shipment existingShipment =
      this.shipmentRepository
        .findByIdForUpdate(shipmentId)
        .orElseThrow(
          () -> new NoSuchElementException("Shipment with id " + shipmentId + " not found"));
    if (existingShipment.getStatus() != ShipmentStatus.CREATED) {
      throw new InvalidStatusException(
          "Shipment should be in created status for it to be updated");
    }
    if (existingShipment.getAssignedVehicle() != null) {
      throw new InvalidStatusException("Cannot update a shipment after a vehicle has been assigned");
    }

    existingShipment.setCargoDescription(shipmentRequest.cargoDescription());
    existingShipment.setWeightKg(shipmentRequest.weightKg());
    existingShipment.setPickup(new Coordinate(shipmentRequest.pickupLatitude(), shipmentRequest.pickupLongitude()));
    existingShipment.setDropoff(new Coordinate(shipmentRequest.dropoffLatitude(), shipmentRequest.dropoffLongitude()));

    return ShipmentResponse.fromEntity(this.shipmentRepository.save(existingShipment));
  }

  @Transactional
  public ShipmentResponse updateShipmentStatus(String shipmentId, ShipmentStatus shipmentStatus) {
    Shipment existingShipment =
      this.shipmentRepository
        .findByIdForUpdate(shipmentId)
        .orElseThrow(
          () -> new NoSuchElementException("Shipment with id " + shipmentId + " not found"));

    if (!(existingShipment.getStatus().equals(ShipmentStatus.CREATED) && shipmentStatus.equals(ShipmentStatus.IN_TRANSIT))
	&& !(existingShipment.getStatus().equals(ShipmentStatus.IN_TRANSIT) && shipmentStatus.equals(ShipmentStatus.DELIVERED)))
    {
      throw new InvalidStatusException("Provided status transition is not valid. Valid transition CREATED->IN_TRANSIT, IN_TRANSIT->DELIVERED");
    }
    if (shipmentStatus == ShipmentStatus.IN_TRANSIT && existingShipment.getAssignedVehicle() == null) {
      throw new InvalidStatusException("A vehicle must be assigned before the shipment can enter transit");
    }

    Vehicle assignedVehicle = existingShipment.getAssignedVehicle();
    if (assignedVehicle.getStatus() != VehicleStatus.ASSIGNED) {
      throw new InvalidStatusException("A vehicle should be in assigned status if carrying a shipment");
    }

    // once a shipment is delivered the assignedVehicle can be moved to IDLE state
    if (shipmentStatus == ShipmentStatus.DELIVERED) {
      assignedVehicle.setStatus(VehicleStatus.IDLE);
    }

    vehicleRepository.save(assignedVehicle);
    existingShipment.setStatus(shipmentStatus);
    return ShipmentResponse.fromEntity(this.shipmentRepository.save(existingShipment));
  }
}

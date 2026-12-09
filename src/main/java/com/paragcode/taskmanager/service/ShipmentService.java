package com.paragcode.taskmanager.service;

import com.paragcode.taskmanager.dto.ShipmentRequest;
import com.paragcode.taskmanager.dto.ShipmentResponse;
import com.paragcode.taskmanager.error.InvalidStatusException;
import com.paragcode.taskmanager.model.Coordinate;
import com.paragcode.taskmanager.model.Shipment;
import com.paragcode.taskmanager.model.ShipmentStatus;
import com.paragcode.taskmanager.repository.ShipmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;


@Service
public class ShipmentService {

  private final ShipmentRepository shipmentRepository;
  private static final int MAX_PAGE_SIZE = 100;

  @Autowired
  public ShipmentService(ShipmentRepository shipmentRepository) {
    this.shipmentRepository = shipmentRepository;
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

  @Transactional
  public ShipmentResponse updateShipment(String shipmentId, ShipmentRequest shipmentRequest) {
    Shipment existingShipment =
      this.shipmentRepository
        .findById(shipmentId)
        .orElseThrow(
          () -> new NoSuchElementException("Shipment with id " + shipmentId + " not found"));
    if (existingShipment.getStatus() != ShipmentStatus.CREATED) {
      throw new InvalidStatusException(
          "Shipment should be in created status for it to be updated");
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
        .findById(shipmentId)
        .orElseThrow(
          () -> new NoSuchElementException("Shipment with id " + shipmentId + " not found"));

    if (!(existingShipment.getStatus().equals(ShipmentStatus.CREATED) && shipmentStatus.equals(ShipmentStatus.IN_TRANSIT))
	&& !(existingShipment.getStatus().equals(ShipmentStatus.IN_TRANSIT) && shipmentStatus.equals(ShipmentStatus.DELIVERED)))
    {
      throw new InvalidStatusException("Provided status transition is not valid. Valid transition CREATED->IN_TRANSIT, IN_TRANSIT->DELIVERED");
    }
    existingShipment.setStatus(shipmentStatus);
    return ShipmentResponse.fromEntity(this.shipmentRepository.save(existingShipment));
  }
}

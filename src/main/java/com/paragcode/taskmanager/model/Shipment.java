package com.paragcode.taskmanager.model;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "shipments")
public class Shipment {
  @Id
  @Column(name = "shipment_id", nullable = false, length = 64)
  private String shipmentId;

  @Embedded
  @AttributeOverrides({
    @AttributeOverride(name = "latitude", column = @Column(name = "pickup_latitude", nullable = false)),
    @AttributeOverride(name = "longitude", column = @Column(name = "pickup_longitude", nullable = false))
  })
  private Coordinate pickup;

  @Embedded
  @AttributeOverrides({
    @AttributeOverride(name = "latitude", column = @Column(name = "dropoff_latitude", nullable = false)),
    @AttributeOverride(name = "longitude", column = @Column(name = "dropoff_longitude", nullable = false))
  })
  private Coordinate dropoff;

  @Column(name = "cargo_description", nullable = false, length = 255)
  private String cargoDescription;

  @Column(name = "weight_kg", nullable = false, precision = 10, scale = 2)
  private BigDecimal weightKg;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private ShipmentStatus status = ShipmentStatus.CREATED;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "assigned_vehicle_id")
  private Vehicle assignedVehicle;

  public Shipment() {
   // Required by JPA
  }

	public Vehicle getAssignedVehicle() {
		return assignedVehicle;
	}

	public void setAssignedVehicle(Vehicle assignedVehicle) {
		this.assignedVehicle = assignedVehicle;
	}

	public Shipment(String shipmentId, Coordinate pickup, Coordinate dropoff,
					String cargoDescription, BigDecimal weightKg, Vehicle vehicle) {
    this.shipmentId = shipmentId;
    this.pickup = pickup;
    this.dropoff = dropoff;
    this.cargoDescription = cargoDescription;
    this.weightKg = weightKg;
    this.status = ShipmentStatus.CREATED;
    this.assignedVehicle = vehicle;
  }

  public Shipment(String shipmentId, Coordinate pickup, Coordinate dropoff,
          String cargoDescription, BigDecimal weightKg) {
    this(shipmentId, pickup, dropoff, cargoDescription, weightKg, null);
  }

  @PrePersist
  void onCreate() {
    if (status == null) {
      status = ShipmentStatus.CREATED;
    }
    if (createdAt == null) {
      createdAt = Instant.now();
    }
  }

  public String getShipmentId() {
    return shipmentId;
  }

  public void setShipmentId(String shipmentId) {
    this.shipmentId = shipmentId;
  }

  public Coordinate getPickup() {
    return pickup;
  }

  public void setPickup(Coordinate pickup) {
    this.pickup = pickup;
  }

  public Coordinate getDropoff() {
    return dropoff;
  }

  public void setDropoff(Coordinate dropoff) {
    this.dropoff = dropoff;
  }

  public String getCargoDescription() {
    return cargoDescription;
  }

  public void setCargoDescription(String cargoDescription) {
    this.cargoDescription = cargoDescription;
  }

  public BigDecimal getWeightKg() {
    return weightKg;
  }

  public void setWeightKg(BigDecimal weightKg) {
    this.weightKg = weightKg;
  }

  public ShipmentStatus getStatus() {
    return status;
  }

  public void setStatus(ShipmentStatus status) {
    this.status = status;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(Instant createdAt) {
    this.createdAt = createdAt;
  }
}

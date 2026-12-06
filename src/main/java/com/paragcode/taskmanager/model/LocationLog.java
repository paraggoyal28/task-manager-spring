package com.paragcode.taskmanager.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name="location_logs")
public class LocationLog {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "vehicle_id", nullable = false, length = 64)
	private String vehicleId;

	@Column(name = "shipment_id", length = 64)
	private String shipmentId;

	@Column(name = "latitude", nullable = false)
	private Double latitude;

	@Column(name = "longitude", nullable = false)
	private Double longitude;

	@Column(name = "recorded_at", nullable = false)
	private Instant recordedAt;

	@Column(name="created_at", nullable=false, updatable=false)
	private Instant createdAt;

	protected LocationLog() {
		// Required by JPA
	}

	public LocationLog(String vehicleId, String shipmentId, Double latitude, Double longitude, Instant recordedAt) {
		this.vehicleId = vehicleId;
		this.shipmentId = shipmentId;
		this.latitude = latitude;
		this.longitude = longitude;
		this.recordedAt = recordedAt;
	}

	@PrePersist
	void onCreate() {
		if (this.createdAt == null) {
			this.createdAt = Instant.now();
		}
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getVehicleId() {
		return vehicleId;
	}

	public void setVehicleId(String vehicleId) {
		this.vehicleId = vehicleId;
	}

	public String getShipmentId() {
		return shipmentId;
	}

	public void setShipmentId(String shipmentId) {
		this.shipmentId = shipmentId;
	}

	public Double getLatitude() {
		return latitude;
	}

	public void setLatitude(Double latitude) {
		this.latitude = latitude;
	}

	public Double getLongitude() {
		return longitude;
	}

	public void setLongitude(Double longitude) {
		this.longitude = longitude;
	}

	public Instant getRecordedAt() {
		return recordedAt;
	}

	public void setRecordedAt(Instant recordedAt) {
		this.recordedAt = recordedAt;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	@Override
	public String toString() {
		return "LocationLog{" +
				"id=" + id +
				", vehicleId='" + vehicleId + '\'' +
				", shipmentId='" + shipmentId + '\'' +
				", latitude=" + latitude +
				", longitude=" + longitude +
				", recordedAt=" + recordedAt +
				", createdAt=" + createdAt +
				'}';
	}
}

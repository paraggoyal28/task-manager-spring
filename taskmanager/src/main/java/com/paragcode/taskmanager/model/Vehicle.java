package com.paragcode.taskmanager.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/* vehicleId should be generate by the API */
@Entity
@Table(name="vehicles")
public class Vehicle {
	// if vehicle id is @Id then findBYId works for it
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private long vehicleId;

	@Column(nullable = false, unique = true, length = 64)
	private String registrationNumber;

	@Column(nullable = false, length = 100)
	private String model;

	@Column(nullable = false)
	private int capacity;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private VehicleStatus status;

	protected Vehicle() {}

	// getters and setters

	public long getVehicleId() {
		return vehicleId;
	}

	public void setVehicleId(long vehicleId) {
		this.vehicleId = vehicleId;
	}

	public String getRegistrationNumber() {
		return registrationNumber;
	}

	public void setRegistrationNumber(String registrationNumber) {
		this.registrationNumber = registrationNumber;
	}

	public String getModel() {
		return model;
	}

	public void setModel(String model) {
		this.model = model;
	}

	public int getCapacity() {
		return capacity;
	}

	public void setCapacity(int capacity) {
		this.capacity = capacity;
	}

	public VehicleStatus getStatus() {
		return status;
	}

	public void setStatus(VehicleStatus status) {
		this.status = status;
	}

	@Override
	public String toString() {
		return "Vehicle{" +
				"vehicleId=" + vehicleId +
				", registrationNumber='" + registrationNumber + '\'' +
				", model='" + model + '\'' +
				", capacity=" + capacity +
				", status=" + status +
				'}';
	}
}
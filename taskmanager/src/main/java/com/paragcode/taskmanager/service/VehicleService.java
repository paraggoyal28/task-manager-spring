package com.paragcode.taskmanager.service;

import com.paragcode.taskmanager.error.DuplicateRegistrationNumberException;
import com.paragcode.taskmanager.model.Vehicle;
import com.paragcode.taskmanager.model.VehicleStatus;
import com.paragcode.taskmanager.repository.VehicleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;

@Service
public class VehicleService {

  private final VehicleRepository vehicleRepository;

  @Autowired
  public VehicleService(VehicleRepository vehicleRepository) {
    this.vehicleRepository = vehicleRepository;
  }

  public Vehicle registerVehicle(Vehicle vehicle) {
    if (vehicleRepository.findByRegistrationNumber(vehicle.getRegistrationNumber()).isPresent()) {
      throw new DuplicateRegistrationNumberException("Vehicle exist with the same registration number");
    }

    return this.vehicleRepository.save(vehicle);
  }

  public Vehicle getVehicleById(Long id) {
    return this.vehicleRepository
        .findById(id)
        .orElseThrow(() -> new NoSuchElementException("Vehicle with id: " + id + " not found"));
  }

  public Page<Vehicle> getAllVehicles(int page,
                                      int size,
                                      VehicleStatus status,
                                      String model,
                                      String registrationNumber) {
    return this.vehicleRepository.search(registrationNumber,
            model,
            status,
            Pageable.ofSize(size).withPage(page));
  }

  public Vehicle updateVehicle(Long vehicleId, Vehicle vehicle) {
    Vehicle existingVehicle =
        this.vehicleRepository
            .findById(vehicleId)
            .orElseThrow(
                () -> new NoSuchElementException("Vehicle with id " + vehicleId + " not found"));
    existingVehicle.setCapacity(vehicle.getCapacity());
    existingVehicle.setModel(vehicle.getModel());

    String newRegistrationNumber = vehicle.getRegistrationNumber();
    if (vehicleRepository.existsByRegistrationNumberAndVehicleIdNot(
            newRegistrationNumber, vehicleId
    )) {
      throw new DuplicateRegistrationNumberException("Another vehicle already uses this registration number");
    }
    existingVehicle.setRegistrationNumber(newRegistrationNumber);
    existingVehicle.setStatus(vehicle.getStatus());
    return vehicleRepository.save(existingVehicle);
  }
}

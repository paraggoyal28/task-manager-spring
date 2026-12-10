package com.paragcode.taskmanager.service;

import com.paragcode.taskmanager.dto.VehicleRequest;
import com.paragcode.taskmanager.error.DuplicateRegistrationNumberException;
import com.paragcode.taskmanager.error.InvalidStatusException;
import com.paragcode.taskmanager.model.Vehicle;
import com.paragcode.taskmanager.model.VehicleStatus;
import com.paragcode.taskmanager.repository.VehicleRepository;
import com.paragcode.taskmanager.utils.Helper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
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

  public Vehicle  registerVehicle(VehicleRequest vehicleRequest) {
    if (vehicleRepository.findByRegistrationNumber(vehicleRequest.registrationNumber()).isPresent()) {
      throw new DuplicateRegistrationNumberException("Vehicle exist with the same registration number");
    }

    Vehicle vehicle = mapToVehicle(vehicleRequest);

    try {
      return this.vehicleRepository.save(vehicle);
    } catch (DataIntegrityViolationException ex) {
      if (Helper.isRegistrationNumberConflict(ex)) {
        throw new DuplicateRegistrationNumberException(
            "Vehicle exists with the same registration number");
      }
      throw ex;
    }
  }

  private Vehicle mapToVehicle(VehicleRequest vehicleRequest) {
    Vehicle vehicle = new Vehicle();
    vehicle.setModel(vehicleRequest.model());
    vehicle.setRegistrationNumber(vehicleRequest.registrationNumber());
    vehicle.setStatus(VehicleStatus.IDLE); // always creating a vehicle to IDLE status
    vehicle.setCapacity(vehicleRequest.capacity());
    return vehicle;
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

  public Vehicle updateVehicle(Long vehicleId, VehicleRequest vehicleRequest) {
    Vehicle existingVehicle =
        this.vehicleRepository
            .findById(vehicleId)
            .orElseThrow(
                () -> new NoSuchElementException("Vehicle with id " + vehicleId + " not found"));
    if (existingVehicle.getStatus() != VehicleStatus.IDLE) {
      throw new InvalidStatusException("Only idle vehicles can be updated");
    }

    existingVehicle.setCapacity(vehicleRequest.capacity());
    existingVehicle.setModel(vehicleRequest.model());

    String newRegistrationNumber = vehicleRequest.registrationNumber();
    if (vehicleRepository.existsByRegistrationNumberAndVehicleIdNot(
            newRegistrationNumber, vehicleId
    )) {
      throw new DuplicateRegistrationNumberException("Another vehicle already uses this registration number");
    }
    existingVehicle.setRegistrationNumber(newRegistrationNumber);
    existingVehicle.setStatus(VehicleStatus.IDLE); // only idle vehicles can be updated

    try {
      return this.vehicleRepository.save(existingVehicle);
    } catch (DataIntegrityViolationException ex) {
      if (Helper.isRegistrationNumberConflict(ex)) {
        throw new DuplicateRegistrationNumberException(
                "Vehicle exists with the same registration number");
      }
      throw ex;
    }
  }
}

package com.driveeasy.crfms.vehicle;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    Optional<Vehicle> findByRegistrationNumber(String registrationNumber);
    List<Vehicle> findByActiveTrue();
    List<Vehicle> findByBranchIdAndActiveTrue(Long branchId);
    List<Vehicle> findByStatus(VehicleStatus status);
}

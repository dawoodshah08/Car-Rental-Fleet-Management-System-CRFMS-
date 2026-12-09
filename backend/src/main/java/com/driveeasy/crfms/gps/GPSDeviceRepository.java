package com.driveeasy.crfms.gps;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface GPSDeviceRepository extends JpaRepository<GPSDevice, Long> {
    Optional<GPSDevice> findByVehicleId(Long vehicleId);
}

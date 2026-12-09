package com.driveeasy.crfms.maintenance;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MaintenanceRepository extends JpaRepository<MaintenanceRecord, Long> {
    List<MaintenanceRecord> findByVehicleIdOrderByScheduledDateDesc(Long vehicleId);
    List<MaintenanceRecord> findByStatusNot(MaintenanceStatus status);
    List<MaintenanceRecord> findByStatus(MaintenanceStatus status);
}

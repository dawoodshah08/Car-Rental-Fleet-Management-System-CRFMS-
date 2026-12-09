package com.driveeasy.crfms.maintenance;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/maintenance")
public class MaintenanceController {

    private final MaintenanceService maintenanceService;

    public MaintenanceController(MaintenanceService maintenanceService) {
        this.maintenanceService = maintenanceService;
    }

    public record ScheduleRequest(
            Long vehicleId,
            LocalDate scheduledDate,
            Integer dueMileage,
            String tasksDescription,
            BigDecimal estimatedCost,
            boolean startImmediately
    ) {}

    public record CompleteRequest(BigDecimal finalCost, String notes) {}

    @GetMapping
    @PreAuthorize("hasAnyRole('FLEET_MANAGER', 'ADMIN', 'BRANCH_STAFF')")
    public List<MaintenanceRecord> getAll() {
        return maintenanceService.getAllRecords();
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('FLEET_MANAGER', 'ADMIN', 'BRANCH_STAFF')")
    public List<MaintenanceRecord> getPending() {
        return maintenanceService.getPendingRecords();
    }

    @GetMapping("/vehicle/{vehicleId}")
    public List<MaintenanceRecord> getVehicleHistory(@PathVariable Long vehicleId) {
        return maintenanceService.getVehicleHistory(vehicleId);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('FLEET_MANAGER', 'ADMIN')")
    public MaintenanceRecord schedule(@RequestBody ScheduleRequest req) {
        return maintenanceService.scheduleMaintenance(
                req.vehicleId(), req.scheduledDate(), req.dueMileage(),
                req.tasksDescription(), req.estimatedCost(), req.startImmediately());
    }

    @PatchMapping("/{id}/start")
    @PreAuthorize("hasAnyRole('FLEET_MANAGER', 'ADMIN')")
    public MaintenanceRecord start(@PathVariable Long id) {
        return maintenanceService.startMaintenance(id);
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('FLEET_MANAGER', 'ADMIN')")
    public MaintenanceRecord complete(@PathVariable Long id, @RequestBody CompleteRequest req) {
        return maintenanceService.completeMaintenance(id, req.finalCost(), req.notes());
    }
}

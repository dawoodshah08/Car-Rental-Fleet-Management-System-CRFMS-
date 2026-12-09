package com.driveeasy.crfms.maintenance;

import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.user.Role;
import com.driveeasy.crfms.user.User;
import com.driveeasy.crfms.user.UserRepository;
import com.driveeasy.crfms.vehicle.Vehicle;
import com.driveeasy.crfms.vehicle.VehicleRepository;
import com.driveeasy.crfms.vehicle.VehicleStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Single-responsibility service for vehicle maintenance scheduling, service alerts,
 * history tracking, and automatic vehicle availability transitions.
 */
@Service
public class MaintenanceService {

    private final MaintenanceRepository maintenanceRepository;
    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public MaintenanceService(MaintenanceRepository maintenanceRepository,
                              VehicleRepository vehicleRepository,
                              UserRepository userRepository,
                              NotificationService notificationService) {
        this.maintenanceRepository = maintenanceRepository;
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    public List<MaintenanceRecord> getAllRecords() {
        return maintenanceRepository.findAll();
    }

    public List<MaintenanceRecord> getPendingRecords() {
        return maintenanceRepository.findByStatusNot(MaintenanceStatus.COMPLETED);
    }

    public List<MaintenanceRecord> getVehicleHistory(Long vehicleId) {
        return maintenanceRepository.findByVehicleIdOrderByScheduledDateDesc(vehicleId);
    }

    @Transactional
    public MaintenanceRecord scheduleMaintenance(Long vehicleId, LocalDate scheduledDate,
                                                 Integer dueMileage, String tasksDescription,
                                                 BigDecimal estimatedCost, boolean startImmediately) {
        Vehicle v = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new NoSuchElementException("Vehicle not found"));

        MaintenanceStatus status = startImmediately ? MaintenanceStatus.IN_PROGRESS : MaintenanceStatus.SCHEDULED;
        MaintenanceRecord record = new MaintenanceRecord(v, scheduledDate, dueMileage, tasksDescription, estimatedCost, status);

        // Trigger alert if due date is within 3 days or due mileage is within 500 km
        boolean dueSoon = (scheduledDate != null && !scheduledDate.isAfter(LocalDate.now().plusDays(3)))
                || (dueMileage != null && v.getMileage() >= (dueMileage - 500));
        record.setAlertTriggered(dueSoon);

        if (startImmediately) {
            v.setStatus(VehicleStatus.UNDER_MAINTENANCE);
            vehicleRepository.save(v);
        }

        MaintenanceRecord saved = maintenanceRepository.save(record);
        if (dueSoon || startImmediately) {
            notifyFleetManagers("Maintenance Alert: " + v.getRegistrationNumber(),
                    "Vehicle " + v.getMake() + " " + v.getModel() + " (" + v.getRegistrationNumber() + ") has maintenance "
                            + status.name() + ": " + tasksDescription);
        }
        return saved;
    }

    @Transactional
    public MaintenanceRecord startMaintenance(Long recordId) {
        MaintenanceRecord record = maintenanceRepository.findById(recordId)
                .orElseThrow(() -> new NoSuchElementException("Maintenance record not found"));
        Vehicle v = record.getVehicle();
        if (v.getStatus() == VehicleStatus.RENTED) {
            throw new IllegalStateException("Cannot put a currently rented vehicle into maintenance.");
        }
        v.setStatus(VehicleStatus.UNDER_MAINTENANCE);
        vehicleRepository.save(v);
        record.setStatus(MaintenanceStatus.IN_PROGRESS);
        return maintenanceRepository.save(record);
    }

    @Transactional
    public MaintenanceRecord completeMaintenance(Long recordId, BigDecimal finalCost, String notes) {
        MaintenanceRecord record = maintenanceRepository.findById(recordId)
                .orElseThrow(() -> new NoSuchElementException("Maintenance record not found"));
        record.setStatus(MaintenanceStatus.COMPLETED);
        record.setCompletedDate(LocalDate.now());
        if (finalCost != null) {
            record.setCost(finalCost);
        }
        if (notes != null && !notes.isBlank()) {
            record.setTasksDescription(record.getTasksDescription() + " | Completed: " + notes);
        }
        Vehicle v = record.getVehicle();
        if (v.isActive()) {
            v.setStatus(VehicleStatus.AVAILABLE);
            vehicleRepository.save(v);
        }
        MaintenanceRecord saved = maintenanceRepository.save(record);
        notifyFleetManagers("Maintenance Completed: " + v.getRegistrationNumber(),
                "Vehicle " + v.getMake() + " " + v.getModel() + " is now AVAILABLE.");
        return saved;
    }

    private void notifyFleetManagers(String title, String message) {
        List<User> managers = userRepository.findByRole(Role.FLEET_MANAGER);
        managers.forEach(m -> notificationService.sendAlert(m, title, message));
    }
}

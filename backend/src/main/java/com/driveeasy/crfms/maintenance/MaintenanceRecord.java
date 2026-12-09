package com.driveeasy.crfms.maintenance;

import com.driveeasy.crfms.vehicle.Vehicle;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Maintenance schedule and service history attached to a Vehicle.
 */
@Entity
@Table(name = "maintenance_records")
public class MaintenanceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    private LocalDate scheduledDate;

    private Integer dueMileage;

    private LocalDate completedDate;

    @Column(nullable = false, length = 500)
    private String tasksDescription;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal cost = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MaintenanceStatus status = MaintenanceStatus.SCHEDULED;

    @Column(nullable = false)
    private boolean alertTriggered = false;

    public MaintenanceRecord() {}

    public MaintenanceRecord(Vehicle vehicle, LocalDate scheduledDate, Integer dueMileage,
                             String tasksDescription, BigDecimal cost, MaintenanceStatus status) {
        this.vehicle = vehicle;
        this.scheduledDate = scheduledDate;
        this.dueMileage = dueMileage;
        this.tasksDescription = tasksDescription;
        this.cost = cost != null ? cost : BigDecimal.ZERO;
        this.status = status;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Vehicle getVehicle() { return vehicle; }
    public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }

    public LocalDate getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }

    public Integer getDueMileage() { return dueMileage; }
    public void setDueMileage(Integer dueMileage) { this.dueMileage = dueMileage; }

    public LocalDate getCompletedDate() { return completedDate; }
    public void setCompletedDate(LocalDate completedDate) { this.completedDate = completedDate; }

    public String getTasksDescription() { return tasksDescription; }
    public void setTasksDescription(String tasksDescription) { this.tasksDescription = tasksDescription; }

    public BigDecimal getCost() { return cost; }
    public void setCost(BigDecimal cost) { this.cost = cost; }

    public MaintenanceStatus getStatus() { return status; }
    public void setStatus(MaintenanceStatus status) { this.status = status; }

    public boolean isAlertTriggered() { return alertTriggered; }
    public void setAlertTriggered(boolean alertTriggered) { this.alertTriggered = alertTriggered; }
}

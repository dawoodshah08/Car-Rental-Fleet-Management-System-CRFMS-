package com.driveeasy.crfms.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Fleet Manager actor overseeing fleet inventory, transfers, maintenance schedules,
 * GPS telemetry, and fleet utilization analytics.
 */
@Entity
@Table(name = "fleet_managers")
public class FleetManager extends User {

    @Column(nullable = false, unique = true, length = 30)
    private String employeeCode;

    @Column(nullable = false, length = 60)
    private String region = "KPK & Northern Region";

    public FleetManager() {
        setRole(Role.FLEET_MANAGER);
    }

    public FleetManager(String fullName, String email, String passwordHash, String phone,
                        String employeeCode, String region) {
        super(fullName, email, passwordHash, phone, Role.FLEET_MANAGER);
        setVerificationStatus(VerificationStatus.VERIFIED);
        this.employeeCode = employeeCode;
        this.region = region;
    }

    @Override
    public String getActorSummary() {
        return "FleetManager [" + employeeCode + " - " + region + "]";
    }

    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
}

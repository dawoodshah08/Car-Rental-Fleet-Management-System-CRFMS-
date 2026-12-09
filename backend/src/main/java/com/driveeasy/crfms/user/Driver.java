package com.driveeasy.crfms.user;

import com.driveeasy.crfms.branch.Branch;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Driver actor assigned to with-driver bookings.
 */
@Entity
@Table(name = "drivers")
public class Driver extends User {

    @Column(nullable = false, length = 40)
    private String licenseNumber;

    private LocalDate licenseExpiry;

    @Column(nullable = false)
    private boolean available = true;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal dailyRate = new BigDecimal("1800.00");

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "branch_id")
    private Branch assignedBranch;

    public Driver() {
        setRole(Role.DRIVER);
    }

    public Driver(String fullName, String email, String passwordHash, String phone,
                  String licenseNumber, LocalDate licenseExpiry, BigDecimal dailyRate, Branch assignedBranch) {
        super(fullName, email, passwordHash, phone, Role.DRIVER);
        setVerificationStatus(VerificationStatus.VERIFIED);
        this.licenseNumber = licenseNumber;
        this.licenseExpiry = licenseExpiry;
        this.dailyRate = dailyRate;
        this.assignedBranch = assignedBranch;
    }

    @Override
    public String getActorSummary() {
        return "Driver [" + getFullName() + ", Available=" + available + "]";
    }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

    public LocalDate getLicenseExpiry() { return licenseExpiry; }
    public void setLicenseExpiry(LocalDate licenseExpiry) { this.licenseExpiry = licenseExpiry; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    public BigDecimal getDailyRate() { return dailyRate; }
    public void setDailyRate(BigDecimal dailyRate) { this.dailyRate = dailyRate; }

    public Branch getAssignedBranch() { return assignedBranch; }
    public void setAssignedBranch(Branch assignedBranch) { this.assignedBranch = assignedBranch; }
}

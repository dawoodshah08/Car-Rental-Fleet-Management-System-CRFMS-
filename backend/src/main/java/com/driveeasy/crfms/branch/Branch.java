package com.driveeasy.crfms.branch;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Represents a DriveEasy Rentals physical branch location.
 * Branches hold city-level pricing overrides such as late fine per hour
 * and cross-branch return fees.
 */
@Entity
@Table(name = "branches")
public class Branch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false, length = 60)
    private String city;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(nullable = false, length = 30)
    private String phone;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal lateFinePerHour = new BigDecimal("500.00");

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal crossBranchReturnFee = new BigDecimal("2500.00");

    public Branch() {}

    public Branch(String name, String city, String address, String phone,
                  BigDecimal lateFinePerHour, BigDecimal crossBranchReturnFee) {
        this.name = name;
        this.city = city;
        this.address = address;
        this.phone = phone;
        this.lateFinePerHour = lateFinePerHour;
        this.crossBranchReturnFee = crossBranchReturnFee;
        this.active = true;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public BigDecimal getLateFinePerHour() { return lateFinePerHour; }
    public void setLateFinePerHour(BigDecimal lateFinePerHour) { this.lateFinePerHour = lateFinePerHour; }

    public BigDecimal getCrossBranchReturnFee() { return crossBranchReturnFee; }
    public void setCrossBranchReturnFee(BigDecimal crossBranchReturnFee) { this.crossBranchReturnFee = crossBranchReturnFee; }
}

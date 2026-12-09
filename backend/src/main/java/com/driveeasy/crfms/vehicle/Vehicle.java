package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.branch.Branch;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Abstract Vehicle base class using JPA JOINED inheritance.
 * Demonstrates Abstraction, Inheritance, and Polymorphism via calculateRent(days, withDriver).
 * GPS telemetry and Maintenance records attach to Vehicle without coupling Vehicle to Booking.
 */
@Entity
@Table(name = "vehicles")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String registrationNumber;

    @Column(nullable = false, length = 50)
    private String make;

    @Column(nullable = false, length = 50)
    private String model;

    @Column(name = "model_year", nullable = false)
    private int year;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VehicleCategory category;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal dailyRate;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal depositAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransmissionType transmission;

    @Column(nullable = false)
    private int seats;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FuelType fuelType;

    @Column(nullable = false)
    private int mileage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private VehicleStatus status = VehicleStatus.AVAILABLE;

    @Column(length = 500)
    private String imageUrl;

    @Column(nullable = false)
    private boolean active = true;

    protected Vehicle() {}

    protected Vehicle(String registrationNumber, String make, String model, int year,
                      VehicleCategory category, Branch branch, BigDecimal dailyRate,
                      BigDecimal depositAmount, TransmissionType transmission, int seats,
                      FuelType fuelType, int mileage, String imageUrl) {
        this.registrationNumber = registrationNumber;
        this.make = make;
        this.model = model;
        this.year = year;
        this.category = category;
        this.branch = branch;
        this.dailyRate = dailyRate;
        this.depositAmount = depositAmount;
        this.transmission = transmission;
        this.seats = seats;
        this.fuelType = fuelType;
        this.mileage = mileage;
        this.imageUrl = imageUrl;
        this.status = VehicleStatus.AVAILABLE;
        this.active = true;
    }

    /**
     * Polymorphic rent calculation overridden by each concrete vehicle category.
     * Liskov Substitution Principle: any Vehicle subtype can be substituted cleanly.
     */
    public abstract BigDecimal calculateRent(int days, boolean withDriver);

    /**
     * Returns a category-specific pricing breakdown label for invoices and UI.
     */
    public abstract String getPricingRuleSummary();

    /**
     * Vehicles under maintenance or out of service cannot be booked.
     */
    public boolean isBookable() {
        return active
                && status != VehicleStatus.UNDER_MAINTENANCE
                && status != VehicleStatus.OUT_OF_SERVICE;
    }

    protected BigDecimal scaleMoney(BigDecimal val) {
        return val.setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }

    public String getMake() { return make; }
    public void setMake(String make) { this.make = make; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public VehicleCategory getCategory() { return category; }
    public void setCategory(VehicleCategory category) { this.category = category; }

    public Branch getBranch() { return branch; }
    public void setBranch(Branch branch) { this.branch = branch; }

    public BigDecimal getDailyRate() { return dailyRate; }
    public void setDailyRate(BigDecimal dailyRate) { this.dailyRate = dailyRate; }

    public BigDecimal getDepositAmount() { return depositAmount; }
    public void setDepositAmount(BigDecimal depositAmount) { this.depositAmount = depositAmount; }

    public TransmissionType getTransmission() { return transmission; }
    public void setTransmission(TransmissionType transmission) { this.transmission = transmission; }

    public int getSeats() { return seats; }
    public void setSeats(int seats) { this.seats = seats; }

    public FuelType getFuelType() { return fuelType; }
    public void setFuelType(FuelType fuelType) { this.fuelType = fuelType; }

    public int getMileage() { return mileage; }
    public void setMileage(int mileage) { this.mileage = mileage; }

    public VehicleStatus getStatus() { return status; }
    public void setStatus(VehicleStatus status) { this.status = status; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}

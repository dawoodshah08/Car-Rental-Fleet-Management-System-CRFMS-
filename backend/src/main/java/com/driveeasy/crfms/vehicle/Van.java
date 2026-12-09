package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.branch.Branch;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * Van vehicle: adds a PKR 800/day cargo/passenger capacity surcharge.
 */
@Entity
@Table(name = "vehicles_van")
public class Van extends Vehicle {

    private int cargoCapacityKg = 900;
    private int slidingDoors = 2;

    public Van() {
        setCategory(VehicleCategory.VAN);
    }

    public Van(String registrationNumber, String make, String model, int year,
               Branch branch, BigDecimal dailyRate, BigDecimal depositAmount,
               TransmissionType transmission, int seats, FuelType fuelType,
               int mileage, String imageUrl, int cargoCapacityKg, int slidingDoors) {
        super(registrationNumber, make, model, year, VehicleCategory.VAN, branch,
                dailyRate, depositAmount, transmission, seats, fuelType, mileage, imageUrl);
        this.cargoCapacityKg = cargoCapacityKg;
        this.slidingDoors = slidingDoors;
    }

    @Override
    public BigDecimal calculateRent(int days, boolean withDriver) {
        int d = Math.max(1, days);
        BigDecimal base = getDailyRate().multiply(BigDecimal.valueOf(d))
                .add(new BigDecimal("800.00").multiply(BigDecimal.valueOf(d))); // Cargo surcharge
        if (withDriver) {
            base = base.add(new BigDecimal("2000.00").multiply(BigDecimal.valueOf(d)));
        }
        return scaleMoney(base);
    }

    @Override
    public String getPricingRuleSummary() {
        return "Van: +PKR 800/day cargo surcharge; Driver +PKR 2,000/day";
    }

    public int getCargoCapacityKg() { return cargoCapacityKg; }
    public void setCargoCapacityKg(int cargoCapacityKg) { this.cargoCapacityKg = cargoCapacityKg; }

    public int getSlidingDoors() { return slidingDoors; }
    public void setSlidingDoors(int slidingDoors) { this.slidingDoors = slidingDoors; }
}

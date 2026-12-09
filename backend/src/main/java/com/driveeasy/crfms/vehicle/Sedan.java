package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.branch.Branch;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * Sedan vehicle: adds a PKR 300/day comfort package fee.
 */
@Entity
@Table(name = "vehicles_sedan")
public class Sedan extends Vehicle {

    private int trunkCapacityLiters = 470;
    private boolean comfortPackage = true;

    public Sedan() {
        setCategory(VehicleCategory.SEDAN);
    }

    public Sedan(String registrationNumber, String make, String model, int year,
                 Branch branch, BigDecimal dailyRate, BigDecimal depositAmount,
                 TransmissionType transmission, int seats, FuelType fuelType,
                 int mileage, String imageUrl, int trunkCapacityLiters, boolean comfortPackage) {
        super(registrationNumber, make, model, year, VehicleCategory.SEDAN, branch,
                dailyRate, depositAmount, transmission, seats, fuelType, mileage, imageUrl);
        this.trunkCapacityLiters = trunkCapacityLiters;
        this.comfortPackage = comfortPackage;
    }

    @Override
    public BigDecimal calculateRent(int days, boolean withDriver) {
        int d = Math.max(1, days);
        BigDecimal base = getDailyRate().multiply(BigDecimal.valueOf(d));
        if (comfortPackage) {
            base = base.add(new BigDecimal("300.00").multiply(BigDecimal.valueOf(d))); // Sedan comfort fee
        }
        if (withDriver) {
            base = base.add(new BigDecimal("1800.00").multiply(BigDecimal.valueOf(d)));
        }
        return scaleMoney(base);
    }

    @Override
    public String getPricingRuleSummary() {
        return "Sedan: +PKR 300/day comfort fee; Driver +PKR 1,800/day";
    }

    public int getTrunkCapacityLiters() { return trunkCapacityLiters; }
    public void setTrunkCapacityLiters(int trunkCapacityLiters) { this.trunkCapacityLiters = trunkCapacityLiters; }

    public boolean isComfortPackage() { return comfortPackage; }
    public void setComfortPackage(boolean comfortPackage) { this.comfortPackage = comfortPackage; }
}

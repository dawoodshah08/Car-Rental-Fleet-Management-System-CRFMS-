package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.branch.Branch;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * SUV vehicle: applies a 12% all-terrain surcharge.
 */
@Entity
@Table(name = "vehicles_suv")
public class SUV extends Vehicle {

    private boolean allWheelDrive = true;
    private int groundClearanceMm = 215;

    public SUV() {
        setCategory(VehicleCategory.SUV);
    }

    public SUV(String registrationNumber, String make, String model, int year,
               Branch branch, BigDecimal dailyRate, BigDecimal depositAmount,
               TransmissionType transmission, int seats, FuelType fuelType,
               int mileage, String imageUrl, boolean allWheelDrive, int groundClearanceMm) {
        super(registrationNumber, make, model, year, VehicleCategory.SUV, branch,
                dailyRate, depositAmount, transmission, seats, fuelType, mileage, imageUrl);
        this.allWheelDrive = allWheelDrive;
        this.groundClearanceMm = groundClearanceMm;
    }

    @Override
    public BigDecimal calculateRent(int days, boolean withDriver) {
        int d = Math.max(1, days);
        BigDecimal base = getDailyRate().multiply(BigDecimal.valueOf(d))
                .multiply(new BigDecimal("1.12")); // 12% all-terrain surcharge
        if (withDriver) {
            base = base.add(new BigDecimal("2200.00").multiply(BigDecimal.valueOf(d)));
        }
        return scaleMoney(base);
    }

    @Override
    public String getPricingRuleSummary() {
        return "SUV: +12% all-terrain surcharge; Driver +PKR 2,200/day";
    }

    public boolean isAllWheelDrive() { return allWheelDrive; }
    public void setAllWheelDrive(boolean allWheelDrive) { this.allWheelDrive = allWheelDrive; }

    public int getGroundClearanceMm() { return groundClearanceMm; }
    public void setGroundClearanceMm(int groundClearanceMm) { this.groundClearanceMm = groundClearanceMm; }
}

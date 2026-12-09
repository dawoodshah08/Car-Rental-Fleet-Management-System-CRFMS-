package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.branch.Branch;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * Economy vehicle: applies a 5% multi-day discount for rentals of 5 or more days.
 */
@Entity
@Table(name = "vehicles_economy")
public class Economy extends Vehicle {

    private boolean ecoModeEnabled = true;

    public Economy() {
        setCategory(VehicleCategory.ECONOMY);
    }

    public Economy(String registrationNumber, String make, String model, int year,
                   Branch branch, BigDecimal dailyRate, BigDecimal depositAmount,
                   TransmissionType transmission, int seats, FuelType fuelType,
                   int mileage, String imageUrl, boolean ecoModeEnabled) {
        super(registrationNumber, make, model, year, VehicleCategory.ECONOMY, branch,
                dailyRate, depositAmount, transmission, seats, fuelType, mileage, imageUrl);
        this.ecoModeEnabled = ecoModeEnabled;
    }

    @Override
    public BigDecimal calculateRent(int days, boolean withDriver) {
        int d = Math.max(1, days);
        BigDecimal base = getDailyRate().multiply(BigDecimal.valueOf(d));
        if (d >= 5) {
            base = base.multiply(new BigDecimal("0.95")); // 5% economy multi-day discount
        }
        if (withDriver) {
            base = base.add(new BigDecimal("1500.00").multiply(BigDecimal.valueOf(d)));
        }
        return scaleMoney(base);
    }

    @Override
    public String getPricingRuleSummary() {
        return "Economy: 5% discount on 5+ days; Driver +PKR 1,500/day";
    }

    public boolean isEcoModeEnabled() { return ecoModeEnabled; }
    public void setEcoModeEnabled(boolean ecoModeEnabled) { this.ecoModeEnabled = ecoModeEnabled; }
}

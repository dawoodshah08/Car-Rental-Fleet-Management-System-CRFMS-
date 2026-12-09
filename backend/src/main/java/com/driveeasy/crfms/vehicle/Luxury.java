package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.branch.Branch;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * Luxury vehicle: applies a 1.25x luxury multiplier + PKR 1,500 flat amenities fee.
 */
@Entity
@Table(name = "vehicles_luxury")
public class Luxury extends Vehicle {

    private boolean chauffeurIncluded = false;

    @Column(length = 255)
    private String amenitiesSummary = "Leather interior, Wi-Fi, panoramic sunroof";

    public Luxury() {
        setCategory(VehicleCategory.LUXURY);
    }

    public Luxury(String registrationNumber, String make, String model, int year,
                  Branch branch, BigDecimal dailyRate, BigDecimal depositAmount,
                  TransmissionType transmission, int seats, FuelType fuelType,
                  int mileage, String imageUrl, boolean chauffeurIncluded, String amenitiesSummary) {
        super(registrationNumber, make, model, year, VehicleCategory.LUXURY, branch,
                dailyRate, depositAmount, transmission, seats, fuelType, mileage, imageUrl);
        this.chauffeurIncluded = chauffeurIncluded;
        this.amenitiesSummary = amenitiesSummary;
    }

    @Override
    public BigDecimal calculateRent(int days, boolean withDriver) {
        int d = Math.max(1, days);
        BigDecimal base = getDailyRate().multiply(BigDecimal.valueOf(d))
                .multiply(new BigDecimal("1.25")) // 1.25x luxury multiplier
                .add(new BigDecimal("1500.00"));  // Flat VIP amenities fee
        if (withDriver && !chauffeurIncluded) {
            base = base.add(new BigDecimal("3000.00").multiply(BigDecimal.valueOf(d)));
        }
        return scaleMoney(base);
    }

    @Override
    public String getPricingRuleSummary() {
        return "Luxury: 1.25x rate multiplier + PKR 1,500 VIP amenities; Driver +PKR 3,000/day";
    }

    public boolean isChauffeurIncluded() { return chauffeurIncluded; }
    public void setChauffeurIncluded(boolean chauffeurIncluded) { this.chauffeurIncluded = chauffeurIncluded; }

    public String getAmenitiesSummary() { return amenitiesSummary; }
    public void setAmenitiesSummary(String amenitiesSummary) { this.amenitiesSummary = amenitiesSummary; }
}

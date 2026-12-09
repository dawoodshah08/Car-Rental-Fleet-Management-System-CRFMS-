package com.driveeasy.crfms.config;

import com.driveeasy.crfms.vehicle.VehicleCategory;
import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Admin-configurable default pricing policy per vehicle category.
 */
@Entity
@Table(name = "category_pricing_configs")
public class CategoryPricingConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 20)
    private VehicleCategory category;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal defaultDailyRate;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal defaultDepositAmount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal lateFinePerHour;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal crossBranchReturnFee;

    @Column(nullable = false)
    private int freeKmPerDay = 250;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal extraKmRate = new BigDecimal("25.00");

    public CategoryPricingConfig() {}

    public CategoryPricingConfig(VehicleCategory category, BigDecimal defaultDailyRate,
                                 BigDecimal defaultDepositAmount, BigDecimal lateFinePerHour,
                                 BigDecimal crossBranchReturnFee, int freeKmPerDay, BigDecimal extraKmRate) {
        this.category = category;
        this.defaultDailyRate = defaultDailyRate;
        this.defaultDepositAmount = defaultDepositAmount;
        this.lateFinePerHour = lateFinePerHour;
        this.crossBranchReturnFee = crossBranchReturnFee;
        this.freeKmPerDay = freeKmPerDay;
        this.extraKmRate = extraKmRate;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public VehicleCategory getCategory() { return category; }
    public void setCategory(VehicleCategory category) { this.category = category; }

    public BigDecimal getDefaultDailyRate() { return defaultDailyRate; }
    public void setDefaultDailyRate(BigDecimal defaultDailyRate) { this.defaultDailyRate = defaultDailyRate; }

    public BigDecimal getDefaultDepositAmount() { return defaultDepositAmount; }
    public void setDefaultDepositAmount(BigDecimal defaultDepositAmount) { this.defaultDepositAmount = defaultDepositAmount; }

    public BigDecimal getLateFinePerHour() { return lateFinePerHour; }
    public void setLateFinePerHour(BigDecimal lateFinePerHour) { this.lateFinePerHour = lateFinePerHour; }

    public BigDecimal getCrossBranchReturnFee() { return crossBranchReturnFee; }
    public void setCrossBranchReturnFee(BigDecimal crossBranchReturnFee) { this.crossBranchReturnFee = crossBranchReturnFee; }

    public int getFreeKmPerDay() { return freeKmPerDay; }
    public void setFreeKmPerDay(int freeKmPerDay) { this.freeKmPerDay = freeKmPerDay; }

    public BigDecimal getExtraKmRate() { return extraKmRate; }
    public void setExtraKmRate(BigDecimal extraKmRate) { this.extraKmRate = extraKmRate; }
}

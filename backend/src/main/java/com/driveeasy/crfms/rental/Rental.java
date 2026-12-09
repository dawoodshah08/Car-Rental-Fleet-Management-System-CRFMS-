package com.driveeasy.crfms.rental;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.inspection.Inspection;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Active or completed Rental lifecycle created at pickup and settled at return.
 * Inspection records belong to Rental.
 */
@Entity
@Table(name = "rentals")
public class Rental {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @Column(nullable = false)
    private LocalDateTime actualPickupAt;

    private LocalDateTime actualReturnAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RentalStatus status = RentalStatus.ACTIVE;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal baseRent = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal driverCharges = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal lateFine = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal fuelShortfallFee = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal extraMileageFee = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal damageCharges = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal crossBranchFee = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal depositHeld = BigDecimal.ZERO;

    /**
     * Positive = net refund to customer; Negative = balance due from customer.
     */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal netRefundOrDue = BigDecimal.ZERO;

    @Column(unique = true, length = 40)
    private String invoiceNumber;

    @OneToMany(mappedBy = "rental", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private List<Inspection> inspections = new ArrayList<>();

    public Rental() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }

    public LocalDateTime getActualPickupAt() { return actualPickupAt; }
    public void setActualPickupAt(LocalDateTime actualPickupAt) { this.actualPickupAt = actualPickupAt; }

    public LocalDateTime getActualReturnAt() { return actualReturnAt; }
    public void setActualReturnAt(LocalDateTime actualReturnAt) { this.actualReturnAt = actualReturnAt; }

    public RentalStatus getStatus() { return status; }
    public void setStatus(RentalStatus status) { this.status = status; }

    public BigDecimal getBaseRent() { return baseRent; }
    public void setBaseRent(BigDecimal baseRent) { this.baseRent = baseRent; }

    public BigDecimal getDriverCharges() { return driverCharges; }
    public void setDriverCharges(BigDecimal driverCharges) { this.driverCharges = driverCharges; }

    public BigDecimal getLateFine() { return lateFine; }
    public void setLateFine(BigDecimal lateFine) { this.lateFine = lateFine; }

    public BigDecimal getFuelShortfallFee() { return fuelShortfallFee; }
    public void setFuelShortfallFee(BigDecimal fuelShortfallFee) { this.fuelShortfallFee = fuelShortfallFee; }

    public BigDecimal getExtraMileageFee() { return extraMileageFee; }
    public void setExtraMileageFee(BigDecimal extraMileageFee) { this.extraMileageFee = extraMileageFee; }

    public BigDecimal getDamageCharges() { return damageCharges; }
    public void setDamageCharges(BigDecimal damageCharges) { this.damageCharges = damageCharges; }

    public BigDecimal getCrossBranchFee() { return crossBranchFee; }
    public void setCrossBranchFee(BigDecimal crossBranchFee) { this.crossBranchFee = crossBranchFee; }

    public BigDecimal getDepositHeld() { return depositHeld; }
    public void setDepositHeld(BigDecimal depositHeld) { this.depositHeld = depositHeld; }

    public BigDecimal getNetRefundOrDue() { return netRefundOrDue; }
    public void setNetRefundOrDue(BigDecimal netRefundOrDue) { this.netRefundOrDue = netRefundOrDue; }

    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }

    public List<Inspection> getInspections() { return inspections; }
    public void setInspections(List<Inspection> inspections) { this.inspections = inspections; }
}

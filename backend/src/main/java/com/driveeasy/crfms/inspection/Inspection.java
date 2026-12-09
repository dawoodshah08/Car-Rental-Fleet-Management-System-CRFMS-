package com.driveeasy.crfms.inspection;

import com.driveeasy.crfms.rental.Rental;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Pickup and Return inspection record belonging to a Rental.
 * Tracks fuel level, odometer, checklist notes, timestamped photo URLs, damage assessment,
 * and customer dispute support.
 */
@Entity
@Table(name = "inspections")
public class Inspection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rental_id", nullable = false)
    private Rental rental;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private InspectionType type;

    @Column(nullable = false)
    private int fuelLevelPercent;

    @Column(nullable = false)
    private int odometerKm;

    @Column(length = 1000)
    private String checklistNotes;

    @Column(length = 1000)
    private String photoUrls;

    @Column(nullable = false)
    private boolean damageReported = false;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal damageCost = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean disputed = false;

    @Column(length = 500)
    private String disputeNotes;

    @Column(length = 100)
    private String inspectedBy;

    @Column(nullable = false)
    private LocalDateTime inspectedAt = LocalDateTime.now();

    public Inspection() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Rental getRental() { return rental; }
    public void setRental(Rental rental) { this.rental = rental; }

    public InspectionType getType() { return type; }
    public void setType(InspectionType type) { this.type = type; }

    public int getFuelLevelPercent() { return fuelLevelPercent; }
    public void setFuelLevelPercent(int fuelLevelPercent) { this.fuelLevelPercent = fuelLevelPercent; }

    public int getOdometerKm() { return odometerKm; }
    public void setOdometerKm(int odometerKm) { this.odometerKm = odometerKm; }

    public String getChecklistNotes() { return checklistNotes; }
    public void setChecklistNotes(String checklistNotes) { this.checklistNotes = checklistNotes; }

    public String getPhotoUrls() { return photoUrls; }
    public void setPhotoUrls(String photoUrls) { this.photoUrls = photoUrls; }

    public boolean isDamageReported() { return damageReported; }
    public void setDamageReported(boolean damageReported) { this.damageReported = damageReported; }

    public BigDecimal getDamageCost() { return damageCost; }
    public void setDamageCost(BigDecimal damageCost) { this.damageCost = damageCost; }

    public boolean isDisputed() { return disputed; }
    public void setDisputed(boolean disputed) { this.disputed = disputed; }

    public String getDisputeNotes() { return disputeNotes; }
    public void setDisputeNotes(String disputeNotes) { this.disputeNotes = disputeNotes; }

    public String getInspectedBy() { return inspectedBy; }
    public void setInspectedBy(String inspectedBy) { this.inspectedBy = inspectedBy; }

    public LocalDateTime getInspectedAt() { return inspectedAt; }
    public void setInspectedAt(LocalDateTime inspectedAt) { this.inspectedAt = inspectedAt; }
}

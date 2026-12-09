package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.user.Driver;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Associates a Driver with a with-driver Booking, tracking trip status.
 */
@Entity
@Table(name = "driver_assignments")
public class DriverAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "driver_id", nullable = false)
    private Driver driver;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DriverAssignmentStatus status = DriverAssignmentStatus.ASSIGNED;

    @Column(nullable = false)
    private LocalDateTime assignedAt = LocalDateTime.now();

    @Column(length = 255)
    private String tripNotes;

    public DriverAssignment() {}

    public DriverAssignment(Booking booking, Driver driver) {
        this.booking = booking;
        this.driver = driver;
        this.status = DriverAssignmentStatus.ASSIGNED;
        this.assignedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }

    public Driver getDriver() { return driver; }
    public void setDriver(Driver driver) { this.driver = driver; }

    public DriverAssignmentStatus getStatus() { return status; }
    public void setStatus(DriverAssignmentStatus status) { this.status = status; }

    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }

    public String getTripNotes() { return tripNotes; }
    public void setTripNotes(String tripNotes) { this.tripNotes = tripNotes; }
}

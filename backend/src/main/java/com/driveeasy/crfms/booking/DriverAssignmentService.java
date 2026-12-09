package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.user.Driver;
import com.driveeasy.crfms.user.DriverRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

/**
 * Single-responsibility service for assigning non-clashing drivers to bookings
 * and updating driver trip statuses.
 */
@Service
public class DriverAssignmentService {

    private final DriverRepository driverRepository;
    private final DriverAssignmentRepository assignmentRepository;
    private final BookingRepository bookingRepository;
    private final NotificationService notificationService;

    public DriverAssignmentService(DriverRepository driverRepository,
                                   DriverAssignmentRepository assignmentRepository,
                                   BookingRepository bookingRepository,
                                   NotificationService notificationService) {
        this.driverRepository = driverRepository;
        this.assignmentRepository = assignmentRepository;
        this.bookingRepository = bookingRepository;
        this.notificationService = notificationService;
    }

    public List<Driver> findAvailableDrivers(LocalDateTime pickupDt, LocalDateTime returnDt) {
        return driverRepository.findByAvailableTrueAndActiveTrue().stream()
                .filter(d -> assignmentRepository.findClashingAssignments(d.getId(), pickupDt, returnDt).isEmpty())
                .collect(Collectors.toList());
    }

    @Transactional
    public DriverAssignment assignDriver(Long bookingId, Long driverId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NoSuchElementException("Booking not found"));
        if (!booking.isWithDriver()) {
            throw new IllegalStateException("This booking is self-drive and does not require a driver.");
        }

        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new NoSuchElementException("Driver not found"));
        if (!driver.isAvailable()) {
            throw new IllegalStateException("Driver is currently unavailable.");
        }

        List<DriverAssignment> clashes = assignmentRepository.findClashingAssignments(
                driverId, booking.getPickupDateTime(), booking.getReturnDateTime());
        if (!clashes.isEmpty()) {
            throw new IllegalStateException("Driver has a clashing trip during this time window.");
        }

        DriverAssignment assignment = new DriverAssignment(booking, driver);
        booking.setDriverAssignment(assignment);
        DriverAssignment saved = assignmentRepository.save(assignment);

        notificationService.sendAlert(driver, "New Trip Assigned: " + booking.getBookingCode(),
                "You have been assigned to " + booking.getVehicle().getMake() + " " + booking.getVehicle().getModel()
                        + " from " + booking.getPickupBranch().getName() + ".");
        notificationService.sendAlert(booking.getCustomer(), "Driver Assigned: " + booking.getBookingCode(),
                "Driver " + driver.getFullName() + " (" + driver.getPhone() + ") has been assigned to your booking.");
        return saved;
    }

    public List<DriverAssignment> getDriverTrips(Long driverId) {
        return assignmentRepository.findByDriverIdOrderByAssignedAtDesc(driverId);
    }

    @Transactional
    public DriverAssignment updateTripStatus(Long assignmentId, Long driverId, DriverAssignmentStatus status, String notes) {
        DriverAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new NoSuchElementException("Assignment not found"));
        if (!assignment.getDriver().getId().equals(driverId)) {
            throw new IllegalStateException("Drivers may only update their own assigned trips.");
        }
        assignment.setStatus(status);
        if (notes != null && !notes.isBlank()) {
            assignment.setTripNotes(notes);
        }
        return assignmentRepository.save(assignment);
    }
}

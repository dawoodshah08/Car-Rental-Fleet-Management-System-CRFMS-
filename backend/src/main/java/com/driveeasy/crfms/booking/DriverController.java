package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.security.UserPrincipal;
import com.driveeasy.crfms.user.Driver;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/drivers")
public class DriverController {

    private final DriverAssignmentService assignmentService;

    public DriverController(DriverAssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    public record AssignDriverRequest(Long bookingId, Long driverId) {}
    public record TripStatusRequest(DriverAssignmentStatus status, String notes) {}

    @GetMapping("/available")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF', 'FLEET_MANAGER', 'ADMIN')")
    public List<Driver> getAvailableDrivers(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime pickupDt,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime returnDt) {
        return assignmentService.findAvailableDrivers(pickupDt, returnDt);
    }

    @PostMapping("/assign")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF', 'ADMIN')")
    public DriverAssignment assignDriver(@RequestBody AssignDriverRequest req) {
        return assignmentService.assignDriver(req.bookingId(), req.driverId());
    }

    @GetMapping("/my-trips")
    @PreAuthorize("hasRole('DRIVER')")
    public List<DriverAssignment> getMyTrips(@AuthenticationPrincipal UserPrincipal principal) {
        return assignmentService.getDriverTrips(principal.getId());
    }

    @PatchMapping("/assignments/{id}/status")
    @PreAuthorize("hasRole('DRIVER')")
    public DriverAssignment updateTripStatus(@PathVariable Long id,
                                             @AuthenticationPrincipal UserPrincipal principal,
                                             @RequestBody TripStatusRequest req) {
        return assignmentService.updateTripStatus(id, principal.getId(), req.status(), req.notes());
    }
}

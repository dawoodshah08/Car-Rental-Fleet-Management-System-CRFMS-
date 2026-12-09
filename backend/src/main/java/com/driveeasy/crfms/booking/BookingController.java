package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.payment.PaymentMethod;
import com.driveeasy.crfms.security.UserPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    public record CreateBookingRequest(
            Long vehicleId,
            Long pickupBranchId,
            Long returnBranchId,
            LocalDateTime pickupDateTime,
            LocalDateTime returnDateTime,
            boolean withDriver,
            PaymentMethod paymentMethod
    ) {}

    public record ModifyBookingRequest(
            LocalDateTime pickupDateTime,
            LocalDateTime returnDateTime,
            Long returnBranchId
    ) {}

    @GetMapping
    @PreAuthorize("hasAnyRole('BRANCH_STAFF', 'FLEET_MANAGER', 'ADMIN')")
    public List<Booking> getAllBookings() {
        return bookingService.getAllBookings();
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<Booking> getMyBookings(@AuthenticationPrincipal UserPrincipal principal) {
        return bookingService.getCustomerBookings(principal.getId());
    }

    @GetMapping("/{id}")
    public Booking getBooking(@PathVariable Long id) {
        return bookingService.getBooking(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public Booking createBooking(@AuthenticationPrincipal UserPrincipal principal,
                                 @RequestBody CreateBookingRequest req) {
        return bookingService.createBooking(
                principal.getId(), req.vehicleId(), req.pickupBranchId(),
                req.returnBranchId(), req.pickupDateTime(), req.returnDateTime(),
                req.withDriver(), req.paymentMethod());
    }

    @PutMapping("/{id}/modify")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'BRANCH_STAFF', 'ADMIN')")
    public Booking modifyBooking(@PathVariable Long id, @RequestBody ModifyBookingRequest req) {
        return bookingService.modifyBooking(id, req.pickupDateTime(), req.returnDateTime(), req.returnBranchId());
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'BRANCH_STAFF', 'ADMIN')")
    public Booking cancelBooking(@PathVariable Long id) {
        return bookingService.cancelBooking(id);
    }
}

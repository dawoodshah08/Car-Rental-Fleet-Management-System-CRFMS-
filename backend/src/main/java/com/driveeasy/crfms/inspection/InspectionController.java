package com.driveeasy.crfms.inspection;

import com.driveeasy.crfms.payment.PaymentMethod;
import com.driveeasy.crfms.rental.Rental;
import com.driveeasy.crfms.rental.RentalRepository;
import com.driveeasy.crfms.security.UserPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/rentals")
public class InspectionController {

    private final InspectionBillingService inspectionBillingService;
    private final RentalRepository rentalRepository;

    public InspectionController(InspectionBillingService inspectionBillingService,
                                RentalRepository rentalRepository) {
        this.inspectionBillingService = inspectionBillingService;
        this.rentalRepository = rentalRepository;
    }

    public record PickupRequest(
            Long bookingId,
            String otpCode,
            int fuelLevelPercent,
            int odometerKm,
            String checklistNotes,
            String photoUrls
    ) {}

    public record ReturnRequest(
            int fuelLevelPercent,
            int odometerKm,
            String checklistNotes,
            String photoUrls,
            boolean damageReported,
            BigDecimal damageCost,
            boolean disputed,
            String disputeNotes,
            PaymentMethod settlementMethod
    ) {}

    @GetMapping
    @PreAuthorize("hasAnyRole('BRANCH_STAFF', 'FLEET_MANAGER', 'ADMIN')")
    public List<Rental> getAllRentals() {
        return rentalRepository.findAll();
    }

    @PostMapping("/pickup")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF', 'ADMIN')")
    public Rental processPickup(@AuthenticationPrincipal UserPrincipal principal,
                                @RequestBody PickupRequest req) {
        return inspectionBillingService.processPickup(
                req.bookingId(), req.otpCode(), req.fuelLevelPercent(),
                req.odometerKm(), req.checklistNotes(), req.photoUrls(),
                principal.getUser().getFullName());
    }

    @PostMapping("/{id}/return")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF', 'ADMIN')")
    public Rental processReturn(@PathVariable Long id,
                                @AuthenticationPrincipal UserPrincipal principal,
                                @RequestBody ReturnRequest req) {
        return inspectionBillingService.processReturn(
                id, req.fuelLevelPercent(), req.odometerKm(),
                req.checklistNotes(), req.photoUrls(), req.damageReported(),
                req.damageCost(), req.disputed(), req.disputeNotes(),
                principal.getUser().getFullName(), req.settlementMethod());
    }
}

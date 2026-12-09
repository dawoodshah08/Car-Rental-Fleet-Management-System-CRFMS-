package com.driveeasy.crfms.inspection;

import com.driveeasy.crfms.agreement.Agreement;
import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.booking.BookingRepository;
import com.driveeasy.crfms.booking.BookingStatus;
import com.driveeasy.crfms.config.CategoryPricingConfig;
import com.driveeasy.crfms.config.CategoryPricingConfigRepository;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.payment.Payment;
import com.driveeasy.crfms.payment.PaymentMethod;
import com.driveeasy.crfms.payment.PaymentStatus;
import com.driveeasy.crfms.payment.PaymentType;
import com.driveeasy.crfms.rental.Rental;
import com.driveeasy.crfms.rental.RentalRepository;
import com.driveeasy.crfms.rental.RentalStatus;
import com.driveeasy.crfms.vehicle.Vehicle;
import com.driveeasy.crfms.vehicle.VehicleRepository;
import com.driveeasy.crfms.vehicle.VehicleSearchService;
import com.driveeasy.crfms.vehicle.VehicleStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Single-responsibility service for Pickup digital agreement & inspection,
 * and Return inspection, itemized billing, deposit settlement, and invoice generation.
 */
@Service
public class InspectionBillingService {

    private final BookingRepository bookingRepository;
    private final RentalRepository rentalRepository;
    private final InspectionRepository inspectionRepository;
    private final VehicleRepository vehicleRepository;
    private final CategoryPricingConfigRepository pricingConfigRepository;
    private final VehicleSearchService vehicleSearchService;
    private final NotificationService notificationService;

    public InspectionBillingService(BookingRepository bookingRepository,
                                    RentalRepository rentalRepository,
                                    InspectionRepository inspectionRepository,
                                    VehicleRepository vehicleRepository,
                                    CategoryPricingConfigRepository pricingConfigRepository,
                                    VehicleSearchService vehicleSearchService,
                                    NotificationService notificationService) {
        this.bookingRepository = bookingRepository;
        this.rentalRepository = rentalRepository;
        this.inspectionRepository = inspectionRepository;
        this.vehicleRepository = vehicleRepository;
        this.pricingConfigRepository = pricingConfigRepository;
        this.vehicleSearchService = vehicleSearchService;
        this.notificationService = notificationService;
    }

    @Transactional
    public Rental processPickup(Long bookingId, String otpCode, int fuelLevelPercent,
                                int odometerKm, String checklistNotes, String photoUrls,
                                String staffName) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NoSuchElementException("Booking not found"));
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new IllegalStateException("Booking must be CONFIRMED to process pickup.");
        }

        Agreement agreement = booking.getAgreement();
        if (agreement == null || !agreement.getOtpCode().equals(otpCode)) {
            throw new IllegalArgumentException("Invalid digital agreement OTP code.");
        }

        LocalDateTime now = LocalDateTime.now();
        agreement.setSignedByCustomer(true);
        agreement.setSignedAt(now);
        agreement.setESignHash(sha256(booking.getBookingCode() + ":" + otpCode + ":" + now));

        Rental rental = new Rental();
        rental.setBooking(booking);
        rental.setActualPickupAt(now);
        rental.setStatus(RentalStatus.ACTIVE);
        rental.setBaseRent(booking.getEstimatedRent());
        rental.setCrossBranchFee(booking.getCrossBranchFee());
        rental.setDepositHeld(booking.getSecurityDeposit());
        Rental savedRental = rentalRepository.save(rental);

        Inspection pickupInspection = new Inspection();
        pickupInspection.setRental(savedRental);
        pickupInspection.setType(InspectionType.PICKUP);
        pickupInspection.setFuelLevelPercent(fuelLevelPercent);
        pickupInspection.setOdometerKm(odometerKm);
        pickupInspection.setChecklistNotes(checklistNotes);
        pickupInspection.setPhotoUrls(photoUrls);
        pickupInspection.setInspectedBy(staffName);
        pickupInspection.setInspectedAt(now);
        inspectionRepository.save(pickupInspection);
        savedRental.getInspections().add(pickupInspection);

        booking.setStatus(BookingStatus.ACTIVE);
        booking.setRental(savedRental);
        bookingRepository.save(booking);

        Vehicle v = booking.getVehicle();
        v.setStatus(VehicleStatus.RENTED);
        v.setMileage(Math.max(v.getMileage(), odometerKm));
        vehicleRepository.save(v);

        notificationService.sendAlert(booking.getCustomer(), "Vehicle Picked Up: " + booking.getBookingCode(),
                "Digital agreement signed. Your rental for " + v.getMake() + " " + v.getModel()
                        + " is now ACTIVE. Return due: " + booking.getReturnDateTime());
        return savedRental;
    }

    @Transactional
    public Rental processReturn(Long rentalId, int fuelLevelPercent, int odometerKm,
                                String checklistNotes, String photoUrls,
                                boolean damageReported, BigDecimal damageCost,
                                boolean disputed, String disputeNotes,
                                String staffName, PaymentMethod settlementMethod) {
        Rental rental = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new NoSuchElementException("Rental not found"));
        if (rental.getStatus() == RentalStatus.COMPLETED) {
            throw new IllegalStateException("Rental is already completed and settled.");
        }

        Booking booking = rental.getBooking();
        Vehicle vehicle = booking.getVehicle();
        LocalDateTime now = LocalDateTime.now();

        Inspection pickup = rental.getInspections().stream()
                .filter(i -> i.getType() == InspectionType.PICKUP)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing pickup inspection record."));

        Inspection returnInspection = new Inspection();
        returnInspection.setRental(rental);
        returnInspection.setType(InspectionType.RETURN);
        returnInspection.setFuelLevelPercent(fuelLevelPercent);
        returnInspection.setOdometerKm(odometerKm);
        returnInspection.setChecklistNotes(checklistNotes);
        returnInspection.setPhotoUrls(photoUrls);
        returnInspection.setDamageReported(damageReported);
        returnInspection.setDamageCost(damageReported && damageCost != null ? damageCost : BigDecimal.ZERO);
        returnInspection.setDisputed(disputed);
        returnInspection.setDisputeNotes(disputeNotes);
        returnInspection.setInspectedBy(staffName);
        returnInspection.setInspectedAt(now);
        inspectionRepository.save(returnInspection);
        rental.getInspections().add(returnInspection);

        // Calculate itemized charges
        int days = vehicleSearchService.calculateDays(booking.getPickupDateTime(), booking.getReturnDateTime());
        BigDecimal totalPolymorphicRent = vehicle.calculateRent(days, booking.isWithDriver());
        BigDecimal selfDriveRent = vehicle.calculateRent(days, false);
        BigDecimal driverCharges = totalPolymorphicRent.subtract(selfDriveRent);

        // Late return fine per hour
        long lateHours = 0;
        if (now.isAfter(booking.getReturnDateTime())) {
            long mins = ChronoUnit.MINUTES.between(booking.getReturnDateTime(), now);
            lateHours = (mins + 59) / 60;
        }
        BigDecimal lateFine = booking.getReturnBranch().getLateFinePerHour()
                .multiply(BigDecimal.valueOf(lateHours));

        // Fuel shortfall fee (PKR 120 per % below pickup fuel level)
        int fuelDiff = Math.max(0, pickup.getFuelLevelPercent() - fuelLevelPercent);
        BigDecimal fuelShortfallFee = BigDecimal.valueOf(fuelDiff).multiply(new BigDecimal("120.00"));

        // Extra mileage fee
        CategoryPricingConfig policy = pricingConfigRepository.findByCategory(vehicle.getCategory()).orElse(null);
        int freeKmPerDay = policy != null ? policy.getFreeKmPerDay() : 250;
        BigDecimal extraKmRate = policy != null ? policy.getExtraKmRate() : new BigDecimal("25.00");
        int drivenKm = Math.max(0, odometerKm - pickup.getOdometerKm());
        int allowedKm = days * freeKmPerDay;
        int extraKm = Math.max(0, drivenKm - allowedKm);
        BigDecimal extraMileageFee = extraKmRate.multiply(BigDecimal.valueOf(extraKm));

        BigDecimal dmg = returnInspection.getDamageCost();
        BigDecimal crossBranch = booking.getCrossBranchFee();

        BigDecimal totalCharges = selfDriveRent
                .add(driverCharges)
                .add(lateFine)
                .add(fuelShortfallFee)
                .add(extraMileageFee)
                .add(dmg)
                .add(crossBranch);

        BigDecimal depositHeld = rental.getDepositHeld();
        // Positive = refund to customer; Negative = balance due from customer
        BigDecimal netRefundOrDue = depositHeld.subtract(totalCharges);

        rental.setActualReturnAt(now);
        rental.setStatus(RentalStatus.COMPLETED);
        rental.setBaseRent(selfDriveRent);
        rental.setDriverCharges(driverCharges);
        rental.setLateFine(lateFine);
        rental.setFuelShortfallFee(fuelShortfallFee);
        rental.setExtraMileageFee(extraMileageFee);
        rental.setDamageCharges(dmg);
        rental.setCrossBranchFee(crossBranch);
        rental.setNetRefundOrDue(netRefundOrDue);
        rental.setInvoiceNumber("INV-" + booking.getBookingCode() + "-" + rental.getId());

        Payment settlement = new Payment(
                booking,
                netRefundOrDue.abs(),
                BigDecimal.ZERO,
                netRefundOrDue.compareTo(BigDecimal.ZERO) >= 0 ? PaymentType.REFUND : PaymentType.FINAL_SETTLEMENT,
                settlementMethod != null ? settlementMethod : PaymentMethod.CARD,
                "STL-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase()
        );
        settlement.setStatus(netRefundOrDue.compareTo(BigDecimal.ZERO) >= 0 ? PaymentStatus.REFUNDED : PaymentStatus.PAID);
        booking.getPayments().add(settlement);
        booking.setStatus(BookingStatus.COMPLETED);

        vehicle.setMileage(Math.max(vehicle.getMileage(), odometerKm));
        vehicle.setBranch(booking.getReturnBranch());
        vehicle.setStatus(VehicleStatus.AVAILABLE);
        vehicleRepository.save(vehicle);

        bookingRepository.save(booking);
        Rental saved = rentalRepository.save(rental);

        String summaryMsg = netRefundOrDue.compareTo(BigDecimal.ZERO) >= 0
                ? "Refund due to you: PKR " + netRefundOrDue
                : "Balance due: PKR " + netRefundOrDue.abs();
        notificationService.sendAlert(booking.getCustomer(), "Return Completed & Invoice Ready: " + rental.getInvoiceNumber(),
                "Your vehicle return has been inspected and settled. " + summaryMsg);
        return saved;
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return UUID.randomUUID().toString();
        }
    }
}

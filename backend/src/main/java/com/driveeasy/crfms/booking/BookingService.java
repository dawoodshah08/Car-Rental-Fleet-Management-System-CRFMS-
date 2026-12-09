package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.agreement.Agreement;
import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.payment.Payment;
import com.driveeasy.crfms.payment.PaymentMethod;
import com.driveeasy.crfms.payment.PaymentStatus;
import com.driveeasy.crfms.payment.PaymentType;
import com.driveeasy.crfms.user.Customer;
import com.driveeasy.crfms.user.CustomerRepository;
import com.driveeasy.crfms.user.VerificationStatus;
import com.driveeasy.crfms.vehicle.Vehicle;
import com.driveeasy.crfms.vehicle.VehicleRepository;
import com.driveeasy.crfms.vehicle.VehicleSearchService;
import com.driveeasy.crfms.vehicle.VehicleStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.UUID;

/**
 * Single-responsibility service for transactional vehicle bookings,
 * eligibility checks, overlap prevention, modification, and cancellation.
 */
@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final BranchRepository branchRepository;
    private final VehicleSearchService vehicleSearchService;
    private final NotificationService notificationService;

    public BookingService(BookingRepository bookingRepository,
                          CustomerRepository customerRepository,
                          VehicleRepository vehicleRepository,
                          BranchRepository branchRepository,
                          VehicleSearchService vehicleSearchService,
                          NotificationService notificationService) {
        this.bookingRepository = bookingRepository;
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.branchRepository = branchRepository;
        this.vehicleSearchService = vehicleSearchService;
        this.notificationService = notificationService;
    }

    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    public List<Booking> getCustomerBookings(Long customerId) {
        return bookingRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    public Booking getBooking(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Booking not found"));
    }

    @Transactional
    public Booking createBooking(Long customerId, Long vehicleId, Long pickupBranchId,
                                 Long returnBranchId, LocalDateTime pickupDt, LocalDateTime returnDt,
                                 boolean withDriver, PaymentMethod paymentMethod) {

        if (pickupDt == null || returnDt == null || !returnDt.isAfter(pickupDt)) {
            throw new IllegalArgumentException("Return date/time must be after pickup date/time.");
        }

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new NoSuchElementException("Customer not found"));

        validateCustomerEligibility(customer, withDriver);

        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new NoSuchElementException("Vehicle not found"));

        if (!vehicle.isBookable()) {
            throw new IllegalStateException("Vehicle " + vehicle.getRegistrationNumber()
                    + " is currently " + vehicle.getStatus() + " and cannot be booked.");
        }

        // Transactional pessimistic lock to prevent double booking
        List<Booking> overlaps = bookingRepository.findOverlappingBookingsForUpdate(vehicleId, pickupDt, returnDt);
        if (!overlaps.isEmpty()) {
            throw new IllegalStateException("Vehicle is already booked for the selected date/time range.");
        }

        Branch pickupBranch = branchRepository.findById(pickupBranchId != null ? pickupBranchId : vehicle.getBranch().getId())
                .orElseThrow(() -> new NoSuchElementException("Pickup branch not found"));
        Branch returnBranch = branchRepository.findById(returnBranchId != null ? returnBranchId : pickupBranch.getId())
                .orElseThrow(() -> new NoSuchElementException("Return branch not found"));

        int days = vehicleSearchService.calculateDays(pickupDt, returnDt);
        BigDecimal estimatedRent = vehicle.calculateRent(days, withDriver);
        BigDecimal crossBranchFee = pickupBranch.getId().equals(returnBranch.getId())
                ? BigDecimal.ZERO
                : returnBranch.getCrossBranchReturnFee();

        Booking booking = new Booking();
        booking.setBookingCode("DE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        booking.setCustomer(customer);
        booking.setVehicle(vehicle);
        booking.setPickupBranch(pickupBranch);
        booking.setReturnBranch(returnBranch);
        booking.setPickupDateTime(pickupDt);
        booking.setReturnDateTime(returnDt);
        booking.setWithDriver(withDriver);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setEstimatedRent(estimatedRent);
        booking.setCrossBranchFee(crossBranchFee);
        booking.setSecurityDeposit(vehicle.getDepositAmount());

        // Generate 6-digit OTP for pickup digital agreement acceptance
        String otp = String.format("%06d", new Random().nextInt(999999));
        Agreement agreement = new Agreement(booking, otp);
        booking.setAgreement(agreement);

        // Record simulated security deposit payment
        Payment depositPayment = new Payment(
                booking,
                vehicle.getDepositAmount(),
                vehicle.getDepositAmount(),
                PaymentType.DEPOSIT,
                paymentMethod != null ? paymentMethod : PaymentMethod.CARD,
                "TXN-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase()
        );
        booking.getPayments().add(depositPayment);

        if (vehicle.getStatus() == VehicleStatus.AVAILABLE) {
            vehicle.setStatus(VehicleStatus.BOOKED);
            vehicleRepository.save(vehicle);
        }

        Booking saved = bookingRepository.save(booking);
        notificationService.sendAlert(customer, "Booking Confirmed: " + saved.getBookingCode(),
                "Your booking for " + vehicle.getMake() + " " + vehicle.getModel()
                        + " (" + pickupDt.toLocalDate() + " to " + returnDt.toLocalDate()
                        + ") is confirmed. Pickup Agreement OTP: " + otp);
        return saved;
    }

    @Transactional
    public Booking modifyBooking(Long bookingId, LocalDateTime newPickupDt, LocalDateTime newReturnDt,
                                 Long newReturnBranchId) {
        Booking booking = getBooking(bookingId);
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new IllegalStateException("Only CONFIRMED bookings can be modified.");
        }
        LocalDateTime pickup = newPickupDt != null ? newPickupDt : booking.getPickupDateTime();
        LocalDateTime ret = newReturnDt != null ? newReturnDt : booking.getReturnDateTime();
        if (!ret.isAfter(pickup)) {
            throw new IllegalArgumentException("Return date/time must be after pickup date/time.");
        }

        List<Booking> overlaps = bookingRepository.findOverlappingBookingsForUpdate(
                booking.getVehicle().getId(), pickup, ret);
        boolean conflict = overlaps.stream().anyMatch(b -> !b.getId().equals(bookingId));
        if (conflict) {
            throw new IllegalStateException("Vehicle is unavailable for the updated time window.");
        }

        booking.setPickupDateTime(pickup);
        booking.setReturnDateTime(ret);
        if (newReturnBranchId != null) {
            Branch returnBranch = branchRepository.findById(newReturnBranchId)
                    .orElseThrow(() -> new NoSuchElementException("Return branch not found"));
            booking.setReturnBranch(returnBranch);
            booking.setCrossBranchFee(booking.getPickupBranch().getId().equals(returnBranch.getId())
                    ? BigDecimal.ZERO
                    : returnBranch.getCrossBranchReturnFee());
        }
        int days = vehicleSearchService.calculateDays(pickup, ret);
        booking.setEstimatedRent(booking.getVehicle().calculateRent(days, booking.isWithDriver()));
        Booking saved = bookingRepository.save(booking);

        notificationService.sendAlert(booking.getCustomer(), "Booking Modified: " + booking.getBookingCode(),
                "Your booking dates/branch have been updated.");
        return saved;
    }

    @Transactional
    public Booking cancelBooking(Long bookingId) {
        Booking booking = getBooking(bookingId);
        if (booking.getStatus() == BookingStatus.ACTIVE || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new IllegalStateException("Cannot cancel an active or completed rental.");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return booking;
        }
        booking.setStatus(BookingStatus.CANCELLED);

        Vehicle v = booking.getVehicle();
        if (v.getStatus() == VehicleStatus.BOOKED) {
            v.setStatus(VehicleStatus.AVAILABLE);
            vehicleRepository.save(v);
        }

        Payment refund = new Payment(
                booking,
                booking.getSecurityDeposit(),
                BigDecimal.ZERO,
                PaymentType.REFUND,
                PaymentMethod.CARD,
                "REF-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase()
        );
        refund.setStatus(PaymentStatus.REFUNDED);
        booking.getPayments().add(refund);

        Booking saved = bookingRepository.save(booking);
        notificationService.sendAlert(booking.getCustomer(), "Booking Cancelled: " + booking.getBookingCode(),
                "Your booking has been cancelled and your security deposit refund has been initiated.");
        return saved;
    }

    private void validateCustomerEligibility(Customer customer, boolean withDriver) {
        if (customer.isBlacklisted()) {
            throw new IllegalStateException("Customer is blacklisted and blocked from making bookings. Reason: "
                    + customer.getBlacklistReason());
        }
        if (customer.getVerificationStatus() == VerificationStatus.REJECTED) {
            throw new IllegalStateException("Customer KYC verification was rejected. Please resubmit valid documents.");
        }
        if (customer.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new IllegalStateException("Customer account must be VERIFIED by branch staff before booking.");
        }
        if (!withDriver) {
            if (!customer.isAdultForSelfDrive()) {
                throw new IllegalStateException("Self-drive rentals are blocked for customers under 21 years of age.");
            }
            if (!customer.hasValidLicense()) {
                throw new IllegalStateException("Self-drive rentals require a valid, non-expired driving license.");
            }
        }
    }
}

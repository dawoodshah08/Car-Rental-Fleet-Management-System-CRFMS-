package com.driveeasy.crfms.config;

import com.driveeasy.crfms.agreement.Agreement;
import com.driveeasy.crfms.booking.*;
import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.feedback.ComplaintStatus;
import com.driveeasy.crfms.feedback.Feedback;
import com.driveeasy.crfms.feedback.FeedbackRepository;
import com.driveeasy.crfms.gps.GPSDevice;
import com.driveeasy.crfms.gps.GPSDeviceRepository;
import com.driveeasy.crfms.inspection.Inspection;
import com.driveeasy.crfms.inspection.InspectionType;
import com.driveeasy.crfms.maintenance.MaintenanceRecord;
import com.driveeasy.crfms.maintenance.MaintenanceRepository;
import com.driveeasy.crfms.maintenance.MaintenanceStatus;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.payment.Payment;
import com.driveeasy.crfms.payment.PaymentMethod;
import com.driveeasy.crfms.payment.PaymentType;
import com.driveeasy.crfms.rental.Rental;
import com.driveeasy.crfms.rental.RentalRepository;
import com.driveeasy.crfms.rental.RentalStatus;
import com.driveeasy.crfms.user.*;
import com.driveeasy.crfms.vehicle.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Seeds realistic sample data on startup when the database is empty.
 * Covers all 5 roles, 3 branches, 5 vehicle categories, bookings, rentals,
 * inspections, maintenance records, notifications, and feedback.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    private final BranchRepository branchRepository;
    private final CategoryPricingConfigRepository pricingRepository;
    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final GPSDeviceRepository gpsRepository;
    private final MaintenanceRepository maintenanceRepository;
    private final BookingRepository bookingRepository;
    private final RentalRepository rentalRepository;
    private final FeedbackRepository feedbackRepository;
    private final NotificationService notificationService;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(BranchRepository branchRepository,
                      CategoryPricingConfigRepository pricingRepository,
                      UserRepository userRepository,
                      VehicleRepository vehicleRepository,
                      GPSDeviceRepository gpsRepository,
                      MaintenanceRepository maintenanceRepository,
                      BookingRepository bookingRepository,
                      RentalRepository rentalRepository,
                      FeedbackRepository feedbackRepository,
                      NotificationService notificationService,
                      PasswordEncoder passwordEncoder) {
        this.branchRepository = branchRepository;
        this.pricingRepository = pricingRepository;
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
        this.gpsRepository = gpsRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.bookingRepository = bookingRepository;
        this.rentalRepository = rentalRepository;
        this.feedbackRepository = feedbackRepository;
        this.notificationService = notificationService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled || branchRepository.count() > 0) {
            return;
        }

        // 1. Branches
        Branch peshawar = branchRepository.save(new Branch(
                "Peshawar Main (University Rd)", "Peshawar",
                "Plot 14, University Road, Peshawar", "+92-91-5841200",
                new BigDecimal("500.00"), new BigDecimal("2500.00")));
        Branch islamabad = branchRepository.save(new Branch(
                "Islamabad Blue Area", "Islamabad",
                "Jinnah Avenue, Sector F-6, Islamabad", "+92-51-2804411",
                new BigDecimal("600.00"), new BigDecimal("2500.00")));
        Branch lahore = branchRepository.save(new Branch(
                "Lahore Gulberg III", "Lahore",
                "Main Boulevard, Gulberg III, Lahore", "+92-42-35758890",
                new BigDecimal("600.00"), new BigDecimal("3000.00")));

        // 2. Category Pricing Policies
        pricingRepository.save(new CategoryPricingConfig(VehicleCategory.ECONOMY, new BigDecimal("4500"), new BigDecimal("15000"), new BigDecimal("400"), new BigDecimal("2000"), 250, new BigDecimal("20")));
        pricingRepository.save(new CategoryPricingConfig(VehicleCategory.SEDAN, new BigDecimal("6500"), new BigDecimal("20000"), new BigDecimal("500"), new BigDecimal("2500"), 250, new BigDecimal("25")));
        pricingRepository.save(new CategoryPricingConfig(VehicleCategory.SUV, new BigDecimal("11000"), new BigDecimal("35000"), new BigDecimal("800"), new BigDecimal("3500"), 300, new BigDecimal("35")));
        pricingRepository.save(new CategoryPricingConfig(VehicleCategory.LUXURY, new BigDecimal("18000"), new BigDecimal("60000"), new BigDecimal("1200"), new BigDecimal("5000"), 250, new BigDecimal("50")));
        pricingRepository.save(new CategoryPricingConfig(VehicleCategory.VAN, new BigDecimal("9500"), new BigDecimal("25000"), new BigDecimal("700"), new BigDecimal("3000"), 300, new BigDecimal("30")));

        String pass = passwordEncoder.encode("password123");

        // 3. Users across all 5 roles
        Admin admin = userRepository.save(new Admin("Tariq Mahmood", "admin@driveeasy.pk", pass, "+92-300-9000001", "ADM-001", true));
        FleetManager fleetMgr = userRepository.save(new FleetManager("Kamran Afridi", "fleet@driveeasy.pk", pass, "+92-300-9000002", "FLT-001", "KPK & Punjab"));
        BranchStaff staffPesh = userRepository.save(new BranchStaff("Usman Khattak", "staff.peshawar@driveeasy.pk", pass, "+92-300-9000003", "STF-PSH-01", peshawar));
        userRepository.save(new BranchStaff("Hina Malik", "staff.islamabad@driveeasy.pk", pass, "+92-300-9000004", "STF-ISB-01", islamabad));

        Driver driver1 = userRepository.save(new Driver("Gul Khan", "driver.khan@driveeasy.pk", pass, "+92-333-9111001", "KPK-DL-88412", LocalDate.now().plusYears(3), new BigDecimal("1800"), peshawar));
        userRepository.save(new Driver("Bilal Ahmed", "driver.bilal@driveeasy.pk", pass, "+92-333-9111002", "ISB-DL-44109", LocalDate.now().plusYears(2), new BigDecimal("2000"), islamabad));

        Customer verifiedCustomer = new Customer("Dawood Shah", "dawood@student.nu.edu.pk", pass, "+92-312-9550571",
                "17301-8844221-1", "PSH-2023-55910", LocalDate.now().plusYears(4), LocalDate.of(2003, 5, 14),
                "Hayatabad Phase 3, Peshawar");
        verifiedCustomer.setVerificationStatus(VerificationStatus.VERIFIED);
        verifiedCustomer.setVerificationNotes("Verified at Peshawar Main branch");
        verifiedCustomer = userRepository.save(verifiedCustomer);

        Customer pendingCustomer = new Customer("Sara Ali", "sara.ali@example.com", pass, "+92-321-5550192",
                "61101-3344551-2", "ISB-2024-11209", LocalDate.now().plusYears(2), LocalDate.of(1999, 8, 22),
                "Sector G-11, Islamabad");
        pendingCustomer.setVerificationStatus(VerificationStatus.PENDING);
        pendingCustomer = userRepository.save(pendingCustomer);

        Customer underageCustomer = new Customer("Zain Raza", "underage@example.com", pass, "+92-345-8881122",
                "17301-1122334-5", "PSH-2025-99011", LocalDate.now().plusYears(1), LocalDate.now().minusYears(19),
                "Saddar, Peshawar");
        underageCustomer.setVerificationStatus(VerificationStatus.VERIFIED);
        userRepository.save(underageCustomer);

        // 4. Vehicles across all 5 categories + GPS
        Vehicle v1 = saveWithGps(new Economy("PSH-2024-101", "Suzuki", "Alto VXR", 2024, peshawar,
                new BigDecimal("4500"), new BigDecimal("15000"), TransmissionType.MANUAL, 4, FuelType.PETROL, 18400,
                "https://images.unsplash.com/photo-1549317661-bd32c8ce0db2?w=600", true), 34.0151, 71.5249);
        Vehicle v2 = saveWithGps(new Economy("ISB-2024-204", "Toyota", "Yaris Hatchback", 2024, islamabad,
                new BigDecimal("5200"), new BigDecimal("18000"), TransmissionType.AUTOMATIC, 5, FuelType.HYBRID, 14200,
                "https://images.unsplash.com/photo-1590362891991-f776e747a588?w=600", true), 33.6844, 73.0479);
        Vehicle v3 = saveWithGps(new Sedan("PSH-2023-305", "Honda", "Civic RS", 2023, peshawar,
                new BigDecimal("7500"), new BigDecimal("25000"), TransmissionType.AUTOMATIC, 5, FuelType.PETROL, 29500,
                "https://images.unsplash.com/photo-1533473359331-0135ef1b58bf?w=600", 495, true), 34.0080, 71.5785);
        Vehicle v4 = saveWithGps(new Sedan("LHR-2024-410", "Toyota", "Corolla Altis", 2024, lahore,
                new BigDecimal("6800"), new BigDecimal("22000"), TransmissionType.AUTOMATIC, 5, FuelType.PETROL, 21000,
                "https://images.unsplash.com/photo-1550355291-bbee04a92027?w=600", 470, true), 31.5204, 74.3587);
        Vehicle v5 = saveWithGps(new SUV("PSH-2024-501", "Toyota", "Fortuner Sigma 4", 2024, peshawar,
                new BigDecimal("13500"), new BigDecimal("45000"), TransmissionType.AUTOMATIC, 7, FuelType.DIESEL, 24800,
                "https://images.unsplash.com/photo-1519641471654-76ce0107ad1b?w=600", true, 225), 34.0259, 71.4800);
        Vehicle v6 = saveWithGps(new Luxury("ISB-2024-601", "Mercedes-Benz", "E-Class E200", 2024, islamabad,
                new BigDecimal("22000"), new BigDecimal("75000"), TransmissionType.AUTOMATIC, 5, FuelType.HYBRID, 9800,
                "https://images.unsplash.com/photo-1563720223185-11003d516935?w=600", false, "Nappa leather, Burmester audio, panoramic roof"), 33.7077, 73.0498);
        Vehicle v7 = saveWithGps(new Van("LHR-2023-701", "Toyota", "HiAce Grand Cabin", 2023, lahore,
                new BigDecimal("10500"), new BigDecimal("30000"), TransmissionType.MANUAL, 12, FuelType.DIESEL, 41200,
                "https://images.unsplash.com/photo-1570125909232-eb263c188f7e?w=600", 1100, 2), 31.4800, 74.3200);
        Vehicle v8 = saveWithGps(new SUV("ISB-2023-512", "Kia", "Sportage AWD", 2023, islamabad,
                new BigDecimal("11000"), new BigDecimal("35000"), TransmissionType.AUTOMATIC, 5, FuelType.PETROL, 34900,
                "https://images.unsplash.com/photo-1606664515524-ed2f786a0bd6?w=600", true, 210), 33.6938, 73.0652);

        // 5. Maintenance records (v8 is UNDER_MAINTENANCE)
        v8.setStatus(VehicleStatus.UNDER_MAINTENANCE);
        vehicleRepository.save(v8);
        MaintenanceRecord m1 = new MaintenanceRecord(v8, LocalDate.now(), 35000, "35,000 km scheduled brake pad & oil service", new BigDecimal("14500"), MaintenanceStatus.IN_PROGRESS);
        m1.setAlertTriggered(true);
        maintenanceRepository.save(m1);

        MaintenanceRecord m2 = new MaintenanceRecord(v3, LocalDate.now().plusDays(2), 30000, "30,000 km transmission fluid & tire rotation", new BigDecimal("18000"), MaintenanceStatus.SCHEDULED);
        m2.setAlertTriggered(true);
        maintenanceRepository.save(m2);

        // 6. Seeded Bookings & Rentals
        // 6a. Completed booking + rental + invoice + feedback
        Booking completedBooking = new Booking();
        completedBooking.setBookingCode("DE-SEED1001");
        completedBooking.setCustomer(verifiedCustomer);
        completedBooking.setVehicle(v3);
        completedBooking.setPickupBranch(peshawar);
        completedBooking.setReturnBranch(peshawar);
        completedBooking.setPickupDateTime(LocalDateTime.now().minusDays(6));
        completedBooking.setReturnDateTime(LocalDateTime.now().minusDays(4));
        completedBooking.setWithDriver(false);
        completedBooking.setStatus(BookingStatus.COMPLETED);
        completedBooking.setEstimatedRent(v3.calculateRent(2, false));
        completedBooking.setCrossBranchFee(BigDecimal.ZERO);
        completedBooking.setSecurityDeposit(v3.getDepositAmount());
        Agreement ag1 = new Agreement(completedBooking, "884422");
        ag1.setSignedByCustomer(true);
        ag1.setSignedAt(LocalDateTime.now().minusDays(6));
        ag1.setESignHash("SEEDED-ESIGN-HASH-1001");
        completedBooking.setAgreement(ag1);
        completedBooking.getPayments().add(new Payment(completedBooking, v3.getDepositAmount(), v3.getDepositAmount(), PaymentType.DEPOSIT, PaymentMethod.CARD, "TXN-SEED-1001"));
        completedBooking = bookingRepository.save(completedBooking);

        Rental r1 = new Rental();
        r1.setBooking(completedBooking);
        r1.setActualPickupAt(LocalDateTime.now().minusDays(6));
        r1.setActualReturnAt(LocalDateTime.now().minusDays(4));
        r1.setStatus(RentalStatus.COMPLETED);
        r1.setBaseRent(v3.calculateRent(2, false));
        r1.setDepositHeld(v3.getDepositAmount());
        r1.setNetRefundOrDue(v3.getDepositAmount().subtract(v3.calculateRent(2, false)));
        r1.setInvoiceNumber("INV-DE-SEED1001-1");
        r1 = rentalRepository.save(r1);

        Inspection p1 = new Inspection();
        p1.setRental(r1);
        p1.setType(InspectionType.PICKUP);
        p1.setFuelLevelPercent(100);
        p1.setOdometerKm(29100);
        p1.setChecklistNotes("Clean exterior, spare tire & jack verified.");
        p1.setInspectedBy(staffPesh.getFullName());
        p1.setInspectedAt(LocalDateTime.now().minusDays(6));
        r1.getInspections().add(p1);

        Inspection ret1 = new Inspection();
        ret1.setRental(r1);
        ret1.setType(InspectionType.RETURN);
        ret1.setFuelLevelPercent(100);
        ret1.setOdometerKm(29500);
        ret1.setChecklistNotes("Returned in good condition, no new scratches.");
        ret1.setInspectedBy(staffPesh.getFullName());
        ret1.setInspectedAt(LocalDateTime.now().minusDays(4));
        r1.getInspections().add(ret1);
        rentalRepository.save(r1);

        Feedback fb1 = new Feedback();
        fb1.setCustomer(verifiedCustomer);
        fb1.setRental(r1);
        fb1.setRating(5);
        fb1.setComment("Smooth pickup at University Road branch and spotless Civic RS!");
        fb1.setComplaint(false);
        fb1.setStatus(ComplaintStatus.RESOLVED);
        feedbackRepository.save(fb1);

        // 6b. Active overdue/late rental (for dashboard visibility)
        Booking activeBooking = new Booking();
        activeBooking.setBookingCode("DE-SEED2002");
        activeBooking.setCustomer(verifiedCustomer);
        activeBooking.setVehicle(v5);
        activeBooking.setPickupBranch(peshawar);
        activeBooking.setReturnBranch(islamabad);
        activeBooking.setPickupDateTime(LocalDateTime.now().minusDays(3));
        activeBooking.setReturnDateTime(LocalDateTime.now().minusHours(4)); // 4 hours overdue
        activeBooking.setWithDriver(true);
        activeBooking.setStatus(BookingStatus.ACTIVE);
        activeBooking.setEstimatedRent(v5.calculateRent(3, true));
        activeBooking.setCrossBranchFee(islamabad.getCrossBranchReturnFee());
        activeBooking.setSecurityDeposit(v5.getDepositAmount());
        Agreement ag2 = new Agreement(activeBooking, "551199");
        ag2.setSignedByCustomer(true);
        ag2.setSignedAt(LocalDateTime.now().minusDays(3));
        activeBooking.setAgreement(ag2);
        activeBooking.setDriverAssignment(new DriverAssignment(activeBooking, driver1));
        activeBooking.getPayments().add(new Payment(activeBooking, v5.getDepositAmount(), v5.getDepositAmount(), PaymentType.DEPOSIT, PaymentMethod.WALLET, "TXN-SEED-2002"));
        v5.setStatus(VehicleStatus.RENTED);
        vehicleRepository.save(v5);
        activeBooking = bookingRepository.save(activeBooking);

        Rental r2 = new Rental();
        r2.setBooking(activeBooking);
        r2.setActualPickupAt(LocalDateTime.now().minusDays(3));
        r2.setStatus(RentalStatus.ACTIVE);
        r2.setBaseRent(v5.calculateRent(3, true));
        r2.setCrossBranchFee(islamabad.getCrossBranchReturnFee());
        r2.setDepositHeld(v5.getDepositAmount());
        r2 = rentalRepository.save(r2);

        Inspection p2 = new Inspection();
        p2.setRental(r2);
        p2.setType(InspectionType.PICKUP);
        p2.setFuelLevelPercent(95);
        p2.setOdometerKm(24500);
        p2.setChecklistNotes("All-terrain tires checked, GPS active.");
        p2.setInspectedBy(staffPesh.getFullName());
        p2.setInspectedAt(LocalDateTime.now().minusDays(3));
        r2.getInspections().add(p2);
        rentalRepository.save(r2);

        // 6c. Confirmed booking ready for pickup (OTP: 123456)
        Booking confirmedBooking = new Booking();
        confirmedBooking.setBookingCode("DE-DEMO3003");
        confirmedBooking.setCustomer(verifiedCustomer);
        confirmedBooking.setVehicle(v1);
        confirmedBooking.setPickupBranch(peshawar);
        confirmedBooking.setReturnBranch(peshawar);
        confirmedBooking.setPickupDateTime(LocalDateTime.now().plusHours(1));
        confirmedBooking.setReturnDateTime(LocalDateTime.now().plusDays(2));
        confirmedBooking.setWithDriver(false);
        confirmedBooking.setStatus(BookingStatus.CONFIRMED);
        confirmedBooking.setEstimatedRent(v1.calculateRent(2, false));
        confirmedBooking.setCrossBranchFee(BigDecimal.ZERO);
        confirmedBooking.setSecurityDeposit(v1.getDepositAmount());
        confirmedBooking.setAgreement(new Agreement(confirmedBooking, "123456"));
        confirmedBooking.getPayments().add(new Payment(confirmedBooking, v1.getDepositAmount(), v1.getDepositAmount(), PaymentType.DEPOSIT, PaymentMethod.CARD, "TXN-DEMO-3003"));
        v1.setStatus(VehicleStatus.BOOKED);
        vehicleRepository.save(v1);
        bookingRepository.save(confirmedBooking);

        // 7. Notifications
        notificationService.sendAlert(verifiedCustomer, "Pickup Reminder: DE-DEMO3003",
                "Your Suzuki Alto VXR is ready at Peshawar Main. Pickup Agreement OTP: 123456");
        notificationService.sendAlert(fleetMgr, "Maintenance Alert: ISB-2023-512",
                "Kia Sportage AWD is currently UNDER_MAINTENANCE (35,000 km service).");
        notificationService.sendAlert(admin, "Late Return Alert: DE-SEED2002",
                "Toyota Fortuner Sigma 4 (PSH-2024-501) is 4 hours overdue for return.");
    }

    private Vehicle saveWithGps(Vehicle v, double lat, double lng) {
        Vehicle saved = vehicleRepository.save(v);
        gpsRepository.save(new GPSDevice("GPS-" + saved.getRegistrationNumber(), saved, lat, lng, 0.0, false));
        return saved;
    }
}

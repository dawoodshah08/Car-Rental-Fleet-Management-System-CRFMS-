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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Seeds realistic sample data on startup when the database is empty.
 * Covers all 5 roles, 3 branches, 5 vehicle categories, bookings, rentals,
 * inspections, maintenance records, notifications, and feedback.
 *
 * Vehicle photos are resolved at startup from each vehicle's own make/model
 * via the public MediaWiki API (en.wikipedia.org/w/api.php), instead of being
 * hardcoded to a handful of Unsplash stock photos that didn't actually match
 * the car, or a watermarked third-party render. Each image is simply the
 * lead photo on that exact model's Wikipedia article, so it's guaranteed to
 * depict the right car, carries no watermark, and needs no API key.
 *
 * This does mean the seeder needs outbound internet access to
 * en.wikipedia.org the first time it runs; if that call fails for any
 * model (offline dev environment, article renamed, etc.) it quietly falls
 * back to a neutral placeholder instead of breaking startup.
 */
@Component
public class DataSeeder implements CommandLineRunner {

        @Value("${app.seed.enabled:true}")
        private boolean seedEnabled;

        private static final String FALLBACK_IMAGE_URL = "https://via.placeholder.com/600x400.png?text=Image+unavailable";

        private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(5))
                        .build();
        private static final ObjectMapper JSON = new ObjectMapper();

        /** Wikipedia article title -> resolved image URL, filled once at startup. */
        private final Map<String, String> wikipediaImageCache = new HashMap<>();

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

        /**
         * Resolves the lead (infobox) photo of the given English Wikipedia article
         * via the public MediaWiki API — no key, no watermark, and guaranteed to
         * depict that exact model since it's that model's own Wikipedia page.
         * Results are cached per article for the life of this seeding run.
         */
        private String wikipediaImage(String articleTitle) {
                return wikipediaImageCache.computeIfAbsent(articleTitle, title -> {
                        try {
                                String encoded = URLEncoder.encode(title, StandardCharsets.UTF_8);
                                String url = "https://en.wikipedia.org/w/api.php?action=query&format=json"
                                                + "&redirects=1&prop=pageimages&piprop=original&titles=" + encoded;
                                HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                                                .timeout(Duration.ofSeconds(8))
                                                .header("User-Agent", "DriveEasy-CRFMS-Seeder/1.0")
                                                .GET()
                                                .build();
                                HttpResponse<String> response = HTTP_CLIENT.send(request,
                                                HttpResponse.BodyHandlers.ofString());
                                if (response.statusCode() != 200) {
                                        return FALLBACK_IMAGE_URL;
                                }
                                JsonNode pages = JSON.readTree(response.body()).path("query").path("pages");
                                Iterator<JsonNode> it = pages.elements();
                                if (it.hasNext()) {
                                        String source = it.next().path("original").path("source").asText(null);
                                        if (source != null && !source.isBlank()) {
                                                return source;
                                        }
                                }
                        } catch (IOException | InterruptedException e) {
                                if (e instanceof InterruptedException) {
                                        Thread.currentThread().interrupt();
                                }
                                // network unavailable / article not found — fall back below
                        }
                        return FALLBACK_IMAGE_URL;
                });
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
                pricingRepository.save(new CategoryPricingConfig(VehicleCategory.ECONOMY, new BigDecimal("4500"),
                                new BigDecimal("15000"), new BigDecimal("400"), new BigDecimal("2000"), 250,
                                new BigDecimal("20")));
                pricingRepository.save(new CategoryPricingConfig(VehicleCategory.SEDAN, new BigDecimal("6500"),
                                new BigDecimal("20000"), new BigDecimal("500"), new BigDecimal("2500"), 250,
                                new BigDecimal("25")));
                pricingRepository.save(new CategoryPricingConfig(VehicleCategory.SUV, new BigDecimal("11000"),
                                new BigDecimal("35000"), new BigDecimal("800"), new BigDecimal("3500"), 300,
                                new BigDecimal("35")));
                pricingRepository.save(new CategoryPricingConfig(VehicleCategory.LUXURY, new BigDecimal("18000"),
                                new BigDecimal("60000"), new BigDecimal("1200"), new BigDecimal("5000"), 250,
                                new BigDecimal("50")));
                pricingRepository.save(new CategoryPricingConfig(VehicleCategory.VAN, new BigDecimal("9500"),
                                new BigDecimal("25000"), new BigDecimal("700"), new BigDecimal("3000"), 300,
                                new BigDecimal("30")));

                String pass = passwordEncoder.encode("password123");

                // 3. Users across all 5 roles
                Admin admin = userRepository.save(new Admin("Tariq Mahmood", "admin@driveeasy.pk", pass,
                                "+92-300-9000001", "ADM-001", true));
                FleetManager fleetMgr = userRepository.save(new FleetManager("Kamran Afridi", "fleet@driveeasy.pk",
                                pass, "+92-300-9000002", "FLT-001", "KPK & Punjab"));
                BranchStaff staffPesh = userRepository.save(new BranchStaff("Usman Khattak",
                                "staff.peshawar@driveeasy.pk", pass, "+92-300-9000003", "STF-PSH-01", peshawar));
                userRepository.save(new BranchStaff("Hina Malik", "staff.islamabad@driveeasy.pk", pass,
                                "+92-300-9000004", "STF-ISB-01", islamabad));

                Driver driver1 = userRepository.save(new Driver("Gul Khan", "driver.khan@driveeasy.pk", pass,
                                "+92-333-9111001", "KPK-DL-88412", LocalDate.now().plusYears(3), new BigDecimal("1800"),
                                peshawar));
                userRepository.save(new Driver("Bilal Ahmed", "driver.bilal@driveeasy.pk", pass, "+92-333-9111002",
                                "ISB-DL-44109", LocalDate.now().plusYears(2), new BigDecimal("2000"), islamabad));

                Customer verifiedCustomer = new Customer("Dawood Shah", "dawood@student.nu.edu.pk", pass,
                                "+92-312-9550571",
                                "17301-8844221-1", "PSH-2023-55910", LocalDate.now().plusYears(4),
                                LocalDate.of(2003, 5, 14),
                                "Hayatabad Phase 3, Peshawar");
                verifiedCustomer.setVerificationStatus(VerificationStatus.VERIFIED);
                verifiedCustomer.setVerificationNotes("Verified at Peshawar Main branch");
                verifiedCustomer = userRepository.save(verifiedCustomer);

                Customer pendingCustomer = new Customer("Sara Ali", "sara.ali@example.com", pass, "+92-321-5550192",
                                "61101-3344551-2", "ISB-2024-11209", LocalDate.now().plusYears(2),
                                LocalDate.of(1999, 8, 22),
                                "Sector G-11, Islamabad");
                pendingCustomer.setVerificationStatus(VerificationStatus.PENDING);
                pendingCustomer = userRepository.save(pendingCustomer);

                Customer underageCustomer = new Customer("Zain Raza", "underage@example.com", pass, "+92-345-8881122",
                                "17301-1122334-5", "PSH-2025-99011", LocalDate.now().plusYears(1),
                                LocalDate.now().minusYears(19),
                                "Saddar, Peshawar");
                underageCustomer.setVerificationStatus(VerificationStatus.VERIFIED);
                userRepository.save(underageCustomer);

                // 4. Vehicles across all 5 categories + GPS
                Vehicle v1 = saveWithGps(new Economy("PSH-2024-101", "Suzuki", "Alto VXR", 2024, peshawar,
                                new BigDecimal("4500"), new BigDecimal("15000"), TransmissionType.MANUAL, 4,
                                FuelType.PETROL, 18400,
                                wikipediaImage("Suzuki Alto"), true), 34.0151,
                                71.5249);
                Vehicle v2 = saveWithGps(new Economy("ISB-2024-204", "Toyota", "Yaris Hatchback", 2024, islamabad,
                                new BigDecimal("5200"), new BigDecimal("18000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.HYBRID, 14200,
                                wikipediaImage("Toyota Yaris"),
                                true), 33.6844, 73.0479);
                Vehicle v3 = saveWithGps(new Sedan("PSH-2023-305", "Honda", "Civic RS", 2023, peshawar,
                                new BigDecimal("7500"), new BigDecimal("25000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.PETROL, 29500,
                                wikipediaImage("Honda Civic"), 495, true),
                                34.0080, 71.5785);
                Vehicle v4 = saveWithGps(new Sedan("LHR-2024-410", "Toyota", "Corolla Altis", 2024, lahore,
                                new BigDecimal("6800"), new BigDecimal("22000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.PETROL, 21000,
                                wikipediaImage("Toyota Corolla"), 470, true), 31.5204,
                                74.3587);
                Vehicle v5 = saveWithGps(new SUV("PSH-2024-501", "Toyota", "Fortuner Sigma 4", 2024, peshawar,
                                new BigDecimal("13500"), new BigDecimal("45000"), TransmissionType.AUTOMATIC, 7,
                                FuelType.DIESEL, 24800,
                                wikipediaImage("Toyota Fortuner"), true, 225),
                                34.0259, 71.4800);
                Vehicle v6 = saveWithGps(new Luxury("ISB-2024-601", "Mercedes-Benz", "E-Class E200", 2024, islamabad,
                                new BigDecimal("22000"), new BigDecimal("75000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.HYBRID, 9800,
                                wikipediaImage("Mercedes-Benz E-Class"), false,
                                "Nappa leather, Burmester audio, panoramic roof"), 33.7077, 73.0498);
                Vehicle v7 = saveWithGps(new Van("LHR-2023-701", "Toyota", "HiAce Grand Cabin", 2023, lahore,
                                new BigDecimal("10500"), new BigDecimal("30000"), TransmissionType.MANUAL, 12,
                                FuelType.DIESEL, 41200,
                                wikipediaImage("Toyota HiAce"), 1100, 2), 31.4800,
                                74.3200);
                Vehicle v8 = saveWithGps(new SUV("ISB-2023-512", "Kia", "Sportage AWD", 2023, islamabad,
                                new BigDecimal("11000"), new BigDecimal("35000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.PETROL, 34900,
                                wikipediaImage("Kia Sportage"), true, 210),
                                33.6938, 73.0652);

                // +20 Additional Vehicles across all 5 categories & 3 branches (Total: 28
                // vehicles)
                saveWithGps(new Economy("PSH-2024-102", "Suzuki", "Cultus VXL", 2024, peshawar,
                                new BigDecimal("4800"), new BigDecimal("15000"), TransmissionType.MANUAL, 5,
                                FuelType.PETROL, 12500,
                                wikipediaImage("Suzuki Cultus"), true), 34.0120,
                                71.5310);
                saveWithGps(new Economy("LHR-2024-103", "Suzuki", "Swift GLX CVT", 2024, lahore,
                                new BigDecimal("5400"), new BigDecimal("18000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.PETROL, 9400,
                                wikipediaImage("Suzuki Swift"), true), 31.5150,
                                74.3480);
                saveWithGps(new Economy("ISB-2023-104", "Kia", "Picanto AT", 2023, islamabad,
                                new BigDecimal("5000"), new BigDecimal("16000"), TransmissionType.AUTOMATIC, 4,
                                FuelType.PETROL, 22100,
                                wikipediaImage("Kia Picanto"), true), 33.6890,
                                73.0510);
                saveWithGps(new Economy("PSH-2024-105", "Toyota", "Aqua Hybrid", 2024, peshawar,
                                new BigDecimal("5600"), new BigDecimal("18000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.HYBRID, 16200,
                                wikipediaImage("Toyota Aqua"), true), 34.0205,
                                71.5420);

                saveWithGps(new Sedan("ISB-2024-306", "Honda", "City Aspire 1.5", 2024, islamabad,
                                new BigDecimal("6600"), new BigDecimal("20000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.PETROL, 15800,
                                wikipediaImage("Honda City"), 510, true),
                                33.6990, 73.0380);
                saveWithGps(new Sedan("LHR-2024-307", "Changan", "Alsvin Lumiere", 2024, lahore,
                                new BigDecimal("6200"), new BigDecimal("20000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.PETROL, 11400,
                                wikipediaImage("Changan Alsvin"), 460, true), 31.5090,
                                74.3610);
                saveWithGps(new Sedan("PSH-2024-308", "Hyundai", "Elantra GLS", 2024, peshawar,
                                new BigDecimal("8200"), new BigDecimal("25000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.PETROL, 13200,
                                wikipediaImage("Hyundai Elantra"), 475, true),
                                34.0040, 71.5610);
                saveWithGps(new Sedan("ISB-2024-309", "Toyota", "Camry Hybrid", 2024, islamabad,
                                new BigDecimal("12500"), new BigDecimal("35000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.HYBRID, 8900,
                                wikipediaImage("Toyota Camry"), 520, true),
                                33.7110, 73.0590);

                saveWithGps(new SUV("LHR-2024-502", "Hyundai", "Tucson AWD", 2024, lahore,
                                new BigDecimal("11500"), new BigDecimal("35000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.PETROL, 17300,
                                wikipediaImage("Hyundai Tucson"), true, 210),
                                31.5290, 74.3510);
                saveWithGps(new SUV("PSH-2024-503", "MG", "HS Exclusive", 2024, peshawar,
                                new BigDecimal("10800"), new BigDecimal("32000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.PETROL, 19800,
                                wikipediaImage("MG HS"), true, 205),
                                34.0180, 71.5090);
                saveWithGps(new SUV("ISB-2024-504", "Haval", "H6 HEV", 2024, islamabad,
                                new BigDecimal("12200"), new BigDecimal("38000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.HYBRID, 10500,
                                wikipediaImage("Haval H6"), true, 215),
                                33.6790, 73.0420);
                saveWithGps(new SUV("LHR-2024-505", "Toyota", "Prado TX-L", 2024, lahore,
                                new BigDecimal("19500"), new BigDecimal("60000"), TransmissionType.AUTOMATIC, 7,
                                FuelType.DIESEL, 14100,
                                wikipediaImage("Toyota Land Cruiser Prado"), true, 225),
                                31.5340, 74.3420);

                saveWithGps(new Luxury("LHR-2024-602", "BMW", "5 Series 520i", 2024, lahore,
                                new BigDecimal("24000"), new BigDecimal("80000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.HYBRID, 7200,
                                wikipediaImage("BMW 5 Series"), false,
                                "M-Sport trim, Harman Kardon, ambient lighting"), 31.5190, 74.3650);
                saveWithGps(new Luxury("PSH-2024-603", "Audi", "A6 Quattro", 2024, peshawar,
                                new BigDecimal("23000"), new BigDecimal("75000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.PETROL, 8400,
                                wikipediaImage("Audi A6"), false,
                                "Virtual cockpit, Matrix LED, Valcona leather"), 34.0110, 71.5180);
                saveWithGps(new Luxury("ISB-2024-604", "Lexus", "RX 350h", 2024, islamabad,
                                new BigDecimal("25000"), new BigDecimal("85000"), TransmissionType.AUTOMATIC, 5,
                                FuelType.HYBRID, 6100,
                                wikipediaImage("Lexus RX"), true,
                                "Chauffeur included, Mark Levinson audio, ventilated seats"), 33.7020, 73.0610);
                saveWithGps(new Luxury("LHR-2024-605", "Porsche", "Panamera 4", 2024, lahore,
                                new BigDecimal("35000"), new BigDecimal("120000"), TransmissionType.AUTOMATIC, 4,
                                FuelType.HYBRID, 4300,
                                wikipediaImage("Porsche Panamera"), false,
                                "Sport Chrono package, Bose surround, adaptive air suspension"), 31.5250, 74.3550);

                saveWithGps(new Van("PSH-2024-702", "Kia", "Carnival Grand", 2024, peshawar,
                                new BigDecimal("14000"), new BigDecimal("40000"), TransmissionType.AUTOMATIC, 8,
                                FuelType.DIESEL, 19200,
                                wikipediaImage("Kia Carnival"), 900, 2), 34.0090,
                                71.5390);
                saveWithGps(new Van("ISB-2023-703", "Hyundai", "Staria Lounge", 2023, islamabad,
                                new BigDecimal("13500"), new BigDecimal("38000"), TransmissionType.AUTOMATIC, 9,
                                FuelType.DIESEL, 23400,
                                wikipediaImage("Hyundai Staria"), 1050, 2), 33.6850,
                                73.0390);
                saveWithGps(new Van("PSH-2023-704", "Suzuki", "APV GLX", 2023, peshawar,
                                new BigDecimal("7800"), new BigDecimal("22000"), TransmissionType.MANUAL, 8,
                                FuelType.PETROL, 32100,
                                wikipediaImage("Suzuki APV"), 850, 2), 34.0160,
                                71.5510);
                saveWithGps(new Van("LHR-2024-705", "Toyota", "Coaster Executive", 2024, lahore,
                                new BigDecimal("18500"), new BigDecimal("50000"), TransmissionType.MANUAL, 22,
                                FuelType.DIESEL, 15600,
                                wikipediaImage("Toyota Coaster"), 1800, 1), 31.5120,
                                74.3490);

                // 5. Maintenance records (v8 is UNDER_MAINTENANCE)
                v8.setStatus(VehicleStatus.UNDER_MAINTENANCE);
                vehicleRepository.save(v8);
                MaintenanceRecord m1 = new MaintenanceRecord(v8, LocalDate.now(), 35000,
                                "35,000 km scheduled brake pad & oil service", new BigDecimal("14500"),
                                MaintenanceStatus.IN_PROGRESS);
                m1.setAlertTriggered(true);
                maintenanceRepository.save(m1);

                MaintenanceRecord m2 = new MaintenanceRecord(v3, LocalDate.now().plusDays(2), 30000,
                                "30,000 km transmission fluid & tire rotation", new BigDecimal("18000"),
                                MaintenanceStatus.SCHEDULED);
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
                completedBooking.getPayments().add(new Payment(completedBooking, v3.getDepositAmount(),
                                v3.getDepositAmount(), PaymentType.DEPOSIT, PaymentMethod.CARD, "TXN-SEED-1001"));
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
                activeBooking.getPayments().add(new Payment(activeBooking, v5.getDepositAmount(), v5.getDepositAmount(),
                                PaymentType.DEPOSIT, PaymentMethod.WALLET, "TXN-SEED-2002"));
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
                confirmedBooking.getPayments().add(new Payment(confirmedBooking, v1.getDepositAmount(),
                                v1.getDepositAmount(), PaymentType.DEPOSIT, PaymentMethod.CARD, "TXN-DEMO-3003"));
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
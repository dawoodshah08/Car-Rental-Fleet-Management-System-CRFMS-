package com.driveeasy.crfms.reporting;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.booking.BookingRepository;
import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.maintenance.MaintenanceRecord;
import com.driveeasy.crfms.maintenance.MaintenanceRepository;
import com.driveeasy.crfms.maintenance.MaintenanceStatus;
import com.driveeasy.crfms.rental.Rental;
import com.driveeasy.crfms.rental.RentalRepository;
import com.driveeasy.crfms.rental.RentalStatus;
import com.driveeasy.crfms.vehicle.Vehicle;
import com.driveeasy.crfms.vehicle.VehicleRepository;
import com.driveeasy.crfms.vehicle.VehicleStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Single-responsibility service for Admin & Fleet Manager analytics,
 * CSV exports, and printable HTML/PDF-ready invoices & reports.
 */
@Service
public class ReportExportService {

    private final BranchRepository branchRepository;
    private final VehicleRepository vehicleRepository;
    private final BookingRepository bookingRepository;
    private final RentalRepository rentalRepository;
    private final MaintenanceRepository maintenanceRepository;

    public ReportExportService(BranchRepository branchRepository,
                               VehicleRepository vehicleRepository,
                               BookingRepository bookingRepository,
                               RentalRepository rentalRepository,
                               MaintenanceRepository maintenanceRepository) {
        this.branchRepository = branchRepository;
        this.vehicleRepository = vehicleRepository;
        this.bookingRepository = bookingRepository;
        this.rentalRepository = rentalRepository;
        this.maintenanceRepository = maintenanceRepository;
    }

    public Map<String, Object> getDashboardAnalytics() {
        List<Branch> branches = branchRepository.findAll();
        List<Vehicle> vehicles = vehicleRepository.findAll();
        List<Booking> bookings = bookingRepository.findAll();
        List<Rental> rentals = rentalRepository.findAll();
        List<MaintenanceRecord> pendingMaintenance = maintenanceRepository.findByStatusNot(MaintenanceStatus.COMPLETED);

        LocalDateTime now = LocalDateTime.now();

        List<Map<String, Object>> activeRentals = new ArrayList<>();
        List<Map<String, Object>> lateRentals = new ArrayList<>();
        Map<Long, BigDecimal> branchRevenueMap = new HashMap<>();
        branches.forEach(b -> branchRevenueMap.put(b.getId(), BigDecimal.ZERO));

        BigDecimal totalRevenue = BigDecimal.ZERO;

        for (Rental r : rentals) {
            Booking b = r.getBooking();
            if (r.getStatus() == RentalStatus.COMPLETED) {
                BigDecimal rentalTotal = r.getBaseRent()
                        .add(r.getDriverCharges())
                        .add(r.getLateFine())
                        .add(r.getFuelShortfallFee())
                        .add(r.getExtraMileageFee())
                        .add(r.getDamageCharges())
                        .add(r.getCrossBranchFee());
                totalRevenue = totalRevenue.add(rentalTotal);
                Long branchId = b.getPickupBranch().getId();
                branchRevenueMap.merge(branchId, rentalTotal, BigDecimal::add);
            } else if (r.getStatus() == RentalStatus.ACTIVE || r.getStatus() == RentalStatus.LATE) {
                boolean isLate = now.isAfter(b.getReturnDateTime());
                Map<String, Object> row = Map.of(
                        "rentalId", r.getId(),
                        "bookingCode", b.getBookingCode(),
                        "customerName", b.getCustomer().getFullName(),
                        "vehicle", b.getVehicle().getMake() + " " + b.getVehicle().getModel() + " (" + b.getVehicle().getRegistrationNumber() + ")",
                        "branch", b.getPickupBranch().getName(),
                        "dueAt", b.getReturnDateTime().toString(),
                        "late", isLate
                );
                activeRentals.add(row);
                if (isLate) {
                    lateRentals.add(row);
                }
            }
        }

        List<Map<String, Object>> revenuePerBranch = branches.stream()
                .map(b -> Map.<String, Object>of(
                        "branchId", b.getId(),
                        "branchName", b.getName(),
                        "city", b.getCity(),
                        "revenue", branchRevenueMap.getOrDefault(b.getId(), BigDecimal.ZERO)
                ))
                .collect(Collectors.toList());

        // Most rented vehicles
        Map<Long, Long> vehicleRentalCounts = bookings.stream()
                .filter(b -> b.getStatus().name().equals("ACTIVE") || b.getStatus().name().equals("COMPLETED"))
                .collect(Collectors.groupingBy(b -> b.getVehicle().getId(), Collectors.counting()));

        List<Map<String, Object>> mostRentedVehicles = vehicles.stream()
                .map(v -> Map.<String, Object>of(
                        "vehicleId", v.getId(),
                        "registration", v.getRegistrationNumber(),
                        "name", v.getMake() + " " + v.getModel(),
                        "category", v.getCategory().name(),
                        "branch", v.getBranch().getName(),
                        "rentalCount", vehicleRentalCounts.getOrDefault(v.getId(), 0L)
                ))
                .sorted((a, b) -> Long.compare((Long) b.get("rentalCount"), (Long) a.get("rentalCount")))
                .limit(5)
                .collect(Collectors.toList());

        // Fleet usage by status
        Map<String, Long> fleetStatusBreakdown = vehicles.stream()
                .collect(Collectors.groupingBy(v -> v.getStatus().name(), Collectors.counting()));

        long rentedOrBooked = vehicles.stream()
                .filter(v -> v.getStatus() == VehicleStatus.RENTED || v.getStatus() == VehicleStatus.BOOKED)
                .count();
        double utilizationPercent = vehicles.isEmpty() ? 0.0 : (rentedOrBooked * 100.0) / vehicles.size();

        return Map.ofEntries(
                Map.entry("totalRevenue", totalRevenue),
                Map.entry("totalVehicles", vehicles.size()),
                Map.entry("totalBookings", bookings.size()),
                Map.entry("utilizationPercent", Math.round(utilizationPercent * 10.0) / 10.0),
                Map.entry("revenuePerBranch", revenuePerBranch),
                Map.entry("activeRentals", activeRentals),
                Map.entry("lateRentals", lateRentals),
                Map.entry("mostRentedVehicles", mostRentedVehicles),
                Map.entry("fleetStatusBreakdown", fleetStatusBreakdown),
                Map.entry("pendingMaintenanceCount", pendingMaintenance.size()),
                Map.entry("pendingMaintenance", pendingMaintenance)
        );
    }

    public String exportBookingsCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("BookingCode,Customer,Vehicle,Category,PickupBranch,ReturnBranch,PickupDate,ReturnDate,WithDriver,Status,EstimatedRent,CrossBranchFee,SecurityDeposit\n");
        for (Booking b : bookingRepository.findAll()) {
            sb.append(csv(b.getBookingCode())).append(",")
              .append(csv(b.getCustomer().getFullName())).append(",")
              .append(csv(b.getVehicle().getMake() + " " + b.getVehicle().getModel() + " (" + b.getVehicle().getRegistrationNumber() + ")")).append(",")
              .append(b.getVehicle().getCategory().name()).append(",")
              .append(csv(b.getPickupBranch().getName())).append(",")
              .append(csv(b.getReturnBranch().getName())).append(",")
              .append(b.getPickupDateTime()).append(",")
              .append(b.getReturnDateTime()).append(",")
              .append(b.isWithDriver()).append(",")
              .append(b.getStatus().name()).append(",")
              .append(b.getEstimatedRent()).append(",")
              .append(b.getCrossBranchFee()).append(",")
              .append(b.getSecurityDeposit()).append("\n");
        }
        return sb.toString();
    }

    public String generatePrintableInvoiceHtml(Long rentalId) {
        Rental r = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new NoSuchElementException("Rental not found"));
        Booking b = r.getBooking();
        BigDecimal totalCharges = r.getBaseRent()
                .add(r.getDriverCharges())
                .add(r.getLateFine())
                .add(r.getFuelShortfallFee())
                .add(r.getExtraMileageFee())
                .add(r.getDamageCharges())
                .add(r.getCrossBranchFee());
        String settlementLabel = r.getNetRefundOrDue().compareTo(BigDecimal.ZERO) >= 0
                ? "Net Refund to Customer" : "Balance Due from Customer";

        return """
                <!DOCTYPE html>
                <html>
                <head>
                  <meta charset="UTF-8"/>
                  <title>DriveEasy Invoice %s</title>
                  <style>
                    body { font-family: Arial, sans-serif; margin: 40px; color: #1f2937; }
                    .header { display: flex; justify-content: space-between; border-bottom: 2px solid #0d6efd; padding-bottom: 16px; }
                    table { width: 100%%; border-collapse: collapse; margin-top: 24px; }
                    th, td { border: 1px solid #d1d5db; padding: 10px; text-align: left; }
                    th { background: #f3f4f6; }
                    .total { font-weight: bold; font-size: 1.1em; background: #e8f0fe; }
                    @media print { .no-print { display: none; } }
                  </style>
                </head>
                <body>
                  <div class="header">
                    <div>
                      <h2 style="margin:0;color:#0d6efd;">DriveEasy Rentals (CRFMS)</h2>
                      <p style="margin:4px 0;">Official Rental Settlement Invoice</p>
                    </div>
                    <div style="text-align:right;">
                      <strong>Invoice #:</strong> %s<br/>
                      <strong>Booking Code:</strong> %s<br/>
                      <strong>Date:</strong> %s
                    </div>
                  </div>
                  <p><strong>Customer:</strong> %s (%s)<br/>
                     <strong>Vehicle:</strong> %s %s (%s - %s)<br/>
                     <strong>Pickup Branch:</strong> %s | <strong>Return Branch:</strong> %s</p>
                  <table>
                    <tr><th>Charge Item</th><th>Amount (PKR)</th></tr>
                    <tr><td>Base Vehicle Rent</td><td>%s</td></tr>
                    <tr><td>Driver Charges</td><td>%s</td></tr>
                    <tr><td>Late Return Fine</td><td>%s</td></tr>
                    <tr><td>Fuel Shortfall Fee</td><td>%s</td></tr>
                    <tr><td>Extra Mileage Fee</td><td>%s</td></tr>
                    <tr><td>Damage Charges</td><td>%s</td></tr>
                    <tr><td>Cross-Branch Return Fee</td><td>%s</td></tr>
                    <tr class="total"><td>Total Charges</td><td>%s</td></tr>
                    <tr><td>Security Deposit Held</td><td>%s</td></tr>
                    <tr class="total"><td>%s</td><td>%s</td></tr>
                  </table>
                  <p style="margin-top:24px;"><button class="no-print" onclick="window.print()">Print / Save as PDF</button></p>
                </body>
                </html>
                """.formatted(
                r.getInvoiceNumber(), r.getInvoiceNumber(), b.getBookingCode(),
                r.getActualReturnAt() != null ? r.getActualReturnAt().toLocalDate() : LocalDateTime.now().toLocalDate(),
                b.getCustomer().getFullName(), b.getCustomer().getEmail(),
                b.getVehicle().getMake(), b.getVehicle().getModel(),
                b.getVehicle().getRegistrationNumber(), b.getVehicle().getCategory(),
                b.getPickupBranch().getName(), b.getReturnBranch().getName(),
                r.getBaseRent(), r.getDriverCharges(), r.getLateFine(),
                r.getFuelShortfallFee(), r.getExtraMileageFee(), r.getDamageCharges(),
                r.getCrossBranchFee(), totalCharges, r.getDepositHeld(),
                settlementLabel, r.getNetRefundOrDue().abs()
        );
    }

    private String csv(String s) {
        if (s == null) return "";
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}

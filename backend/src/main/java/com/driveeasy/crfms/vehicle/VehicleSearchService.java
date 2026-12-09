package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.booking.BookingRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Single-responsibility service for searching vehicles with live availability
 * across branches and calculating polymorphic rent estimates.
 */
@Service
public class VehicleSearchService {

    private final VehicleRepository vehicleRepository;
    private final BookingRepository bookingRepository;

    public VehicleSearchService(VehicleRepository vehicleRepository, BookingRepository bookingRepository) {
        this.vehicleRepository = vehicleRepository;
        this.bookingRepository = bookingRepository;
    }

    public List<Vehicle> searchAvailableVehicles(
            String city,
            Long branchId,
            LocalDateTime pickupDt,
            LocalDateTime returnDt,
            VehicleCategory category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            TransmissionType transmission,
            Integer minSeats) {

        List<Vehicle> allActive = vehicleRepository.findByActiveTrue();

        return allActive.stream()
                .filter(Vehicle::isBookable)
                .filter(v -> city == null || city.isBlank() || v.getBranch().getCity().equalsIgnoreCase(city.trim()))
                .filter(v -> branchId == null || v.getBranch().getId().equals(branchId))
                .filter(v -> category == null || v.getCategory() == category)
                .filter(v -> minPrice == null || v.getDailyRate().compareTo(minPrice) >= 0)
                .filter(v -> maxPrice == null || v.getDailyRate().compareTo(maxPrice) <= 0)
                .filter(v -> transmission == null || v.getTransmission() == transmission)
                .filter(v -> minSeats == null || v.getSeats() >= minSeats)
                .filter(v -> {
                    if (pickupDt != null && returnDt != null && returnDt.isAfter(pickupDt)) {
                        return bookingRepository.findOverlappingBookings(v.getId(), pickupDt, returnDt).isEmpty();
                    }
                    return v.getStatus() == VehicleStatus.AVAILABLE;
                })
                .collect(Collectors.toList());
    }

    public int calculateDays(LocalDateTime pickupDt, LocalDateTime returnDt) {
        long hours = ChronoUnit.HOURS.between(pickupDt, returnDt);
        return (int) Math.max(1, (hours + 23) / 24);
    }
}

package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.gps.GPSDevice;
import com.driveeasy.crfms.gps.GPSDeviceRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final VehicleSearchService searchService;
    private final VehicleManagementService managementService;
    private final GPSDeviceRepository gpsDeviceRepository;

    public VehicleController(VehicleSearchService searchService,
                             VehicleManagementService managementService,
                             GPSDeviceRepository gpsDeviceRepository) {
        this.searchService = searchService;
        this.managementService = managementService;
        this.gpsDeviceRepository = gpsDeviceRepository;
    }

    public record CreateVehicleRequest(
            VehicleCategory category,
            String registrationNumber,
            String make,
            String model,
            int year,
            Long branchId,
            BigDecimal dailyRate,
            BigDecimal depositAmount,
            TransmissionType transmission,
            int seats,
            FuelType fuelType,
            int mileage,
            String imageUrl
    ) {}

    public record UpdateVehicleRequest(
            BigDecimal dailyRate,
            BigDecimal depositAmount,
            TransmissionType transmission,
            int seats,
            FuelType fuelType,
            int mileage,
            String imageUrl,
            VehicleStatus status
    ) {}

    @GetMapping("/search")
    public List<Vehicle> searchVehicles(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime pickupDt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime returnDt,
            @RequestParam(required = false) VehicleCategory category,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) TransmissionType transmission,
            @RequestParam(required = false) Integer minSeats) {
        return searchService.searchAvailableVehicles(city, branchId, pickupDt, returnDt,
                category, minPrice, maxPrice, transmission, minSeats);
    }

    @GetMapping
    public List<Vehicle> getAllVehicles() {
        return managementService.getAllVehicles();
    }

    @GetMapping("/{id}")
    public Vehicle getVehicle(@PathVariable Long id) {
        return managementService.getVehicle(id);
    }

    @GetMapping("/{id}/quote")
    public Map<String, Object> getRentQuote(@PathVariable Long id,
                                            @RequestParam(defaultValue = "1") int days,
                                            @RequestParam(defaultValue = "false") boolean withDriver) {
        Vehicle v = managementService.getVehicle(id);
        return Map.of(
                "vehicleId", v.getId(),
                "category", v.getCategory().name(),
                "days", days,
                "withDriver", withDriver,
                "estimatedRent", v.calculateRent(days, withDriver),
                "depositAmount", v.getDepositAmount(),
                "ruleSummary", v.getPricingRuleSummary()
        );
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('FLEET_MANAGER', 'ADMIN')")
    public Vehicle createVehicle(@RequestBody CreateVehicleRequest req) {
        return managementService.createVehicle(
                req.category(), req.registrationNumber(), req.make(), req.model(),
                req.year(), req.branchId(), req.dailyRate(), req.depositAmount(),
                req.transmission(), req.seats(), req.fuelType(), req.mileage(), req.imageUrl());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('FLEET_MANAGER', 'ADMIN')")
    public Vehicle updateVehicle(@PathVariable Long id, @RequestBody UpdateVehicleRequest req) {
        return managementService.updateVehicle(id, req.dailyRate(), req.depositAmount(),
                req.transmission(), req.seats(), req.fuelType(), req.mileage(), req.imageUrl(), req.status());
    }

    @PatchMapping("/{id}/transfer")
    @PreAuthorize("hasAnyRole('FLEET_MANAGER', 'ADMIN')")
    public Vehicle transferBranch(@PathVariable Long id, @RequestParam Long targetBranchId) {
        return managementService.transferBranch(id, targetBranchId);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('FLEET_MANAGER', 'ADMIN')")
    public Vehicle deactivateVehicle(@PathVariable Long id) {
        return managementService.deactivateVehicle(id);
    }

    @GetMapping("/{id}/gps")
    @PreAuthorize("hasAnyRole('FLEET_MANAGER', 'ADMIN', 'BRANCH_STAFF')")
    public GPSDevice getGpsTelemetry(@PathVariable Long id) {
        return gpsDeviceRepository.findByVehicleId(id)
                .orElseThrow(() -> new NoSuchElementException("GPS device not found for vehicle"));
    }

    @GetMapping("/gps/all")
    @PreAuthorize("hasAnyRole('FLEET_MANAGER', 'ADMIN', 'BRANCH_STAFF')")
    public List<GPSDevice> getAllGpsTelemetry() {
        return gpsDeviceRepository.findAll();
    }
}

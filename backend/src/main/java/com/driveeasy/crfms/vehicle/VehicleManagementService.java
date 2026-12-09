package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.gps.GPSDevice;
import com.driveeasy.crfms.gps.GPSDeviceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Single-responsibility service for Fleet Management: adding, editing,
 * deactivating, transferring branches, and updating vehicle statuses.
 */
@Service
public class VehicleManagementService {

    private final VehicleRepository vehicleRepository;
    private final BranchRepository branchRepository;
    private final GPSDeviceRepository gpsDeviceRepository;

    public VehicleManagementService(VehicleRepository vehicleRepository,
                                    BranchRepository branchRepository,
                                    GPSDeviceRepository gpsDeviceRepository) {
        this.vehicleRepository = vehicleRepository;
        this.branchRepository = branchRepository;
        this.gpsDeviceRepository = gpsDeviceRepository;
    }

    public List<Vehicle> getAllVehicles() {
        return vehicleRepository.findAll();
    }

    public Vehicle getVehicle(Long id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Vehicle not found"));
    }

    @Transactional
    public Vehicle createVehicle(VehicleCategory category, String registrationNumber, String make,
                                 String model, int year, Long branchId, BigDecimal dailyRate,
                                 BigDecimal depositAmount, TransmissionType transmission, int seats,
                                 FuelType fuelType, int mileage, String imageUrl) {
        if (vehicleRepository.findByRegistrationNumber(registrationNumber).isPresent()) {
            throw new IllegalStateException("Vehicle with registration " + registrationNumber + " already exists.");
        }
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new NoSuchElementException("Branch not found"));

        Vehicle vehicle = switch (category) {
            case ECONOMY -> new Economy(registrationNumber, make, model, year, branch, dailyRate, depositAmount, transmission, seats, fuelType, mileage, imageUrl, true);
            case SEDAN -> new Sedan(registrationNumber, make, model, year, branch, dailyRate, depositAmount, transmission, seats, fuelType, mileage, imageUrl, 470, true);
            case SUV -> new SUV(registrationNumber, make, model, year, branch, dailyRate, depositAmount, transmission, seats, fuelType, mileage, imageUrl, true, 220);
            case LUXURY -> new Luxury(registrationNumber, make, model, year, branch, dailyRate, depositAmount, transmission, seats, fuelType, mileage, imageUrl, false, "Leather seats, panoramic roof, Wi-Fi");
            case VAN -> new Van(registrationNumber, make, model, year, branch, dailyRate, depositAmount, transmission, seats, fuelType, mileage, imageUrl, 950, 2);
        };

        Vehicle saved = vehicleRepository.save(vehicle);

        // Attach a GPS telemetry device automatically to every new fleet vehicle
        GPSDevice gps = new GPSDevice("GPS-" + registrationNumber, saved, 34.0151, 71.5249, 0.0, false);
        gpsDeviceRepository.save(gps);
        return saved;
    }

    @Transactional
    public Vehicle updateVehicle(Long id, BigDecimal dailyRate, BigDecimal depositAmount,
                                 TransmissionType transmission, int seats, FuelType fuelType,
                                 int mileage, String imageUrl, VehicleStatus status) {
        Vehicle v = getVehicle(id);
        if (dailyRate != null) v.setDailyRate(dailyRate);
        if (depositAmount != null) v.setDepositAmount(depositAmount);
        if (transmission != null) v.setTransmission(transmission);
        if (seats > 0) v.setSeats(seats);
        if (fuelType != null) v.setFuelType(fuelType);
        if (mileage >= 0) v.setMileage(mileage);
        if (imageUrl != null && !imageUrl.isBlank()) v.setImageUrl(imageUrl);
        if (status != null) v.setStatus(status);
        return vehicleRepository.save(v);
    }

    @Transactional
    public Vehicle transferBranch(Long vehicleId, Long targetBranchId) {
        Vehicle v = getVehicle(vehicleId);
        if (v.getStatus() == VehicleStatus.RENTED || v.getStatus() == VehicleStatus.BOOKED) {
            throw new IllegalStateException("Cannot transfer a vehicle that is currently booked or rented.");
        }
        Branch target = branchRepository.findById(targetBranchId)
                .orElseThrow(() -> new NoSuchElementException("Target branch not found"));
        v.setBranch(target);
        return vehicleRepository.save(v);
    }

    @Transactional
    public Vehicle deactivateVehicle(Long vehicleId) {
        Vehicle v = getVehicle(vehicleId);
        if (v.getStatus() == VehicleStatus.RENTED) {
            throw new IllegalStateException("Cannot deactivate a vehicle currently on an active rental.");
        }
        v.setActive(false);
        v.setStatus(VehicleStatus.OUT_OF_SERVICE);
        return vehicleRepository.save(v);
    }
}

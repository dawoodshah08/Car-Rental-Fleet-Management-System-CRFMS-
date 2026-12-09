package com.driveeasy.crfms.booking;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Booking> findByPickupBranchIdOrderByCreatedAtDesc(Long branchId);

    /**
     * Pessimistic write lock query to prevent double-booking under concurrent requests.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.vehicle.id = :vehicleId " +
           "AND b.status IN (com.driveeasy.crfms.booking.BookingStatus.CONFIRMED, com.driveeasy.crfms.booking.BookingStatus.ACTIVE) " +
           "AND b.pickupDateTime < :returnDt AND b.returnDateTime > :pickupDt")
    List<Booking> findOverlappingBookingsForUpdate(
            @Param("vehicleId") Long vehicleId,
            @Param("pickupDt") LocalDateTime pickupDt,
            @Param("returnDt") LocalDateTime returnDt);

    @Query("SELECT b FROM Booking b WHERE b.vehicle.id = :vehicleId " +
           "AND b.status IN (com.driveeasy.crfms.booking.BookingStatus.CONFIRMED, com.driveeasy.crfms.booking.BookingStatus.ACTIVE) " +
           "AND b.pickupDateTime < :returnDt AND b.returnDateTime > :pickupDt")
    List<Booking> findOverlappingBookings(
            @Param("vehicleId") Long vehicleId,
            @Param("pickupDt") LocalDateTime pickupDt,
            @Param("returnDt") LocalDateTime returnDt);
}

package com.driveeasy.crfms.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface DriverAssignmentRepository extends JpaRepository<DriverAssignment, Long> {
    List<DriverAssignment> findByDriverIdOrderByAssignedAtDesc(Long driverId);

    @Query("SELECT da FROM DriverAssignment da WHERE da.driver.id = :driverId " +
           "AND da.status IN (com.driveeasy.crfms.booking.DriverAssignmentStatus.ASSIGNED, com.driveeasy.crfms.booking.DriverAssignmentStatus.EN_ROUTE) " +
           "AND da.booking.pickupDateTime < :returnDt AND da.booking.returnDateTime > :pickupDt")
    List<DriverAssignment> findClashingAssignments(
            @Param("driverId") Long driverId,
            @Param("pickupDt") LocalDateTime pickupDt,
            @Param("returnDt") LocalDateTime returnDt);
}

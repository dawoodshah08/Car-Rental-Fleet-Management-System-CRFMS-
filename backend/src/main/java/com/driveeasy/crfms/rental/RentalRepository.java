package com.driveeasy.crfms.rental;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RentalRepository extends JpaRepository<Rental, Long> {
    Optional<Rental> findByBookingId(Long bookingId);
    List<Rental> findByStatus(RentalStatus status);
}

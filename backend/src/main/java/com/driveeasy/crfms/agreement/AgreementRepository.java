package com.driveeasy.crfms.agreement;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AgreementRepository extends JpaRepository<Agreement, Long> {
    Optional<Agreement> findByBookingId(Long bookingId);
}

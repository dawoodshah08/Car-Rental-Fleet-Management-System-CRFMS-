package com.driveeasy.crfms.feedback;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    List<Feedback> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Feedback> findAllByOrderByCreatedAtDesc();
}

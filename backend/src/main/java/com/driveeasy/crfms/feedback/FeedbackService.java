package com.driveeasy.crfms.feedback;

import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.rental.Rental;
import com.driveeasy.crfms.rental.RentalRepository;
import com.driveeasy.crfms.user.Customer;
import com.driveeasy.crfms.user.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Single-responsibility service for customer ratings, complaints, and staff resolution.
 */
@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final RentalRepository rentalRepository;
    private final CustomerRepository customerRepository;
    private final NotificationService notificationService;

    public FeedbackService(FeedbackRepository feedbackRepository,
                           RentalRepository rentalRepository,
                           CustomerRepository customerRepository,
                           NotificationService notificationService) {
        this.feedbackRepository = feedbackRepository;
        this.rentalRepository = rentalRepository;
        this.customerRepository = customerRepository;
        this.notificationService = notificationService;
    }

    public List<Feedback> getAllFeedback() {
        return feedbackRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<Feedback> getCustomerFeedback(Long customerId) {
        return feedbackRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    @Transactional
    public Feedback submitFeedback(Long customerId, Long rentalId, int rating, String comment, boolean complaint) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5.");
        }
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new NoSuchElementException("Customer not found"));
        Rental rental = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new NoSuchElementException("Rental not found"));
        if (!rental.getBooking().getCustomer().getId().equals(customerId)) {
            throw new IllegalStateException("You can only submit feedback for your own rentals.");
        }

        Feedback fb = new Feedback();
        fb.setCustomer(customer);
        fb.setRental(rental);
        fb.setRating(rating);
        fb.setComment(comment);
        fb.setComplaint(complaint);
        fb.setStatus(complaint ? ComplaintStatus.OPEN : ComplaintStatus.RESOLVED);
        return feedbackRepository.save(fb);
    }

    @Transactional
    public Feedback resolveComplaint(Long feedbackId, ComplaintStatus status, String resolution) {
        Feedback fb = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new NoSuchElementException("Feedback not found"));
        fb.setStatus(status);
        fb.setStaffResolution(resolution);
        if (status == ComplaintStatus.RESOLVED) {
            fb.setResolvedAt(LocalDateTime.now());
        }
        Feedback saved = feedbackRepository.save(fb);

        notificationService.sendAlert(fb.getCustomer(), "Complaint Update (#" + fb.getId() + ")",
                "Your complaint status is now " + status + ". Resolution: " + resolution);
        return saved;
    }
}

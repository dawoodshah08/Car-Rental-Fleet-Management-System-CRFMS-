package com.driveeasy.crfms.user;

import com.driveeasy.crfms.notification.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Single-responsibility service for Customer KYC document submission,
 * staff verification (approve/reject), and blacklisting.
 */
@Service
public class CustomerVerificationService {

    private final CustomerRepository customerRepository;
    private final NotificationService notificationService;

    public CustomerVerificationService(CustomerRepository customerRepository,
                                       NotificationService notificationService) {
        this.customerRepository = customerRepository;
        this.notificationService = notificationService;
    }

    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    public List<Customer> getPendingCustomers() {
        return customerRepository.findByVerificationStatus(VerificationStatus.PENDING);
    }

    public Customer getCustomer(Long customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new NoSuchElementException("Customer not found"));
    }

    @Transactional
    public Customer submitKycDocuments(Long customerId, String cnic, String licenseNumber,
                                         LocalDate licenseExpiry, LocalDate dateOfBirth,
                                         String address, String cnicImageUrl, String licenseImageUrl) {
        Customer customer = getCustomer(customerId);
        customer.setCnic(cnic);
        customer.setLicenseNumber(licenseNumber);
        customer.setLicenseExpiry(licenseExpiry);
        customer.setDateOfBirth(dateOfBirth);
        customer.setAddress(address);
        if (cnicImageUrl != null && !cnicImageUrl.isBlank()) {
            customer.setCnicImageUrl(cnicImageUrl);
        }
        if (licenseImageUrl != null && !licenseImageUrl.isBlank()) {
            customer.setLicenseImageUrl(licenseImageUrl);
        }
        customer.setVerificationStatus(VerificationStatus.PENDING);
        customer.setVerificationNotes("Submitted for branch staff review");
        Customer saved = customerRepository.save(customer);

        notificationService.sendAlert(saved, "KYC Documents Submitted",
                "Your CNIC and driving license documents have been submitted and are pending branch staff review.");
        return saved;
    }

    @Transactional
    public Customer verifyCustomer(Long customerId, boolean approved, String notes) {
        Customer customer = getCustomer(customerId);
        if (approved) {
            customer.setVerificationStatus(VerificationStatus.VERIFIED);
            customer.setVerificationNotes(notes != null && !notes.isBlank() ? notes : "Documents verified by branch staff");
            notificationService.sendAlert(customer, "Account Verified",
                    "Congratulations! Your CNIC and driving license have been verified. You may now book vehicles.");
        } else {
            customer.setVerificationStatus(VerificationStatus.REJECTED);
            customer.setVerificationNotes(notes != null && !notes.isBlank() ? notes : "Documents rejected");
            notificationService.sendAlert(customer, "Verification Rejected",
                    "Your KYC verification was rejected. Reason: " + customer.getVerificationNotes());
        }
        return customerRepository.save(customer);
    }

    @Transactional
    public Customer setBlacklistStatus(Long customerId, boolean blacklisted, String reason) {
        Customer customer = getCustomer(customerId);
        customer.setBlacklisted(blacklisted);
        customer.setBlacklistReason(blacklisted ? reason : null);
        Customer saved = customerRepository.save(customer);

        if (blacklisted) {
            notificationService.sendAlert(saved, "Account Blacklisted",
                    "Your account has been blacklisted. Reason: " + reason);
        } else {
            notificationService.sendAlert(saved, "Blacklist Lifted",
                    "Your account blacklist restriction has been removed.");
        }
        return saved;
    }
}

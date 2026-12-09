package com.driveeasy.crfms.user;

import com.driveeasy.crfms.security.UserPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api")
public class UserController {

    private final UserRepository userRepository;
    private final CustomerVerificationService verificationService;

    public UserController(UserRepository userRepository,
                          CustomerVerificationService verificationService) {
        this.userRepository = userRepository;
        this.verificationService = verificationService;
    }

    public record KycRequest(
            String cnic,
            String licenseNumber,
            LocalDate licenseExpiry,
            LocalDate dateOfBirth,
            String address,
            String cnicImageUrl,
            String licenseImageUrl
    ) {}

    public record VerifyRequest(boolean approved, String notes) {}
    public record BlacklistRequest(boolean blacklisted, String reason) {}
    public record RoleUpdateRequest(Role role) {}

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @PatchMapping("/users/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public User updateUserRole(@PathVariable Long id, @RequestBody RoleUpdateRequest req) {
        User u = userRepository.findById(id).orElseThrow(() -> new NoSuchElementException("User not found"));
        u.setRole(req.role());
        return userRepository.save(u);
    }

    @PatchMapping("/users/{id}/unlock")
    @PreAuthorize("hasRole('ADMIN')")
    public User unlockUser(@PathVariable Long id) {
        User u = userRepository.findById(id).orElseThrow(() -> new NoSuchElementException("User not found"));
        u.resetFailedLogins();
        return userRepository.save(u);
    }

    @PatchMapping("/users/{id}/active")
    @PreAuthorize("hasRole('ADMIN')")
    public User toggleActive(@PathVariable Long id, @RequestParam boolean active) {
        User u = userRepository.findById(id).orElseThrow(() -> new NoSuchElementException("User not found"));
        u.setActive(active);
        return userRepository.save(u);
    }

    @GetMapping("/customers")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF', 'ADMIN', 'FLEET_MANAGER')")
    public List<Customer> getAllCustomers() {
        return verificationService.getAllCustomers();
    }

    @GetMapping("/customers/pending")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF', 'ADMIN')")
    public List<Customer> getPendingCustomers() {
        return verificationService.getPendingCustomers();
    }

    @GetMapping("/customers/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    public Customer getMyCustomerProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return verificationService.getCustomer(principal.getId());
    }

    @PostMapping("/customers/kyc")
    @PreAuthorize("hasRole('CUSTOMER')")
    public Customer submitKyc(@AuthenticationPrincipal UserPrincipal principal,
                              @RequestBody KycRequest req) {
        return verificationService.submitKycDocuments(
                principal.getId(), req.cnic(), req.licenseNumber(),
                req.licenseExpiry(), req.dateOfBirth(), req.address(),
                req.cnicImageUrl(), req.licenseImageUrl());
    }

    @PatchMapping("/customers/{id}/verify")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF', 'ADMIN')")
    public Customer verifyCustomer(@PathVariable Long id, @RequestBody VerifyRequest req) {
        return verificationService.verifyCustomer(id, req.approved(), req.notes());
    }

    @PatchMapping("/customers/{id}/blacklist")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF', 'ADMIN')")
    public Customer blacklistCustomer(@PathVariable Long id, @RequestBody BlacklistRequest req) {
        return verificationService.setBlacklistStatus(id, req.blacklisted(), req.reason());
    }
}

package com.driveeasy.crfms.user;

import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Map;

/**
 * Handles registration, login with failed-attempt lockout, and account profile lookup.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final NotificationService notificationService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil, NotificationService notificationService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.notificationService = notificationService;
    }

    @Transactional
    public Map<String, Object> registerCustomer(String fullName, String email, String password,
                                                String phone, String cnic, String licenseNumber,
                                                LocalDate licenseExpiry, LocalDate dateOfBirth, String address) {
        if (userRepository.existsByEmail(email)) {
            throw new IllegalStateException("An account with this email already exists.");
        }
        Customer customer = new Customer(
                fullName,
                email.trim().toLowerCase(),
                passwordEncoder.encode(password),
                phone,
                cnic,
                licenseNumber,
                licenseExpiry,
                dateOfBirth,
                address
        );
        if (cnic != null && !cnic.isBlank()) {
            customer.setVerificationStatus(VerificationStatus.PENDING);
        }
        Customer saved = userRepository.save(customer);
        notificationService.sendAlert(saved, "Welcome to DriveEasy Rentals",
                "Your customer account has been created. Please ensure your CNIC and driving license are submitted for verification.");

        String token = jwtUtil.generateToken(saved.getId(), saved.getEmail(), saved.getRole().name());
        return buildAuthResponse(saved, token);
    }

    @Transactional
    public Map<String, Object> login(String email, String password) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password."));

        if (!user.isActive()) {
            throw new IllegalStateException("Account is deactivated. Contact administrator.");
        }
        if (user.isAccountLocked()) {
            throw new IllegalStateException("Account locked after " + User.MAX_FAILED_ATTEMPTS + " failed login attempts. Contact administrator to unlock.");
        }

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            user.recordFailedLogin();
            userRepository.save(user);
            if (user.isAccountLocked()) {
                throw new IllegalStateException("Account locked due to too many failed login attempts.");
            }
            int remaining = User.MAX_FAILED_ATTEMPTS - user.getFailedLoginAttempts();
            throw new IllegalArgumentException("Invalid email or password. Attempts remaining: " + remaining);
        }

        user.resetFailedLogins();
        userRepository.save(user);
        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole().name());
        return buildAuthResponse(user, token);
    }

    public Map<String, Object> buildAuthResponse(User user, String token) {
        return Map.of(
                "token", token,
                "user", Map.of(
                        "id", user.getId(),
                        "fullName", user.getFullName(),
                        "email", user.getEmail(),
                        "phone", user.getPhone(),
                        "role", user.getRole().name(),
                        "verificationStatus", user.getVerificationStatus().name(),
                        "blacklisted", user.isBlacklisted(),
                        "summary", user.getActorSummary()
                )
        );
    }
}

package com.driveeasy.crfms.user;

import com.driveeasy.crfms.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public record RegisterRequest(
            @NotBlank String fullName,
            @NotBlank @Email String email,
            @NotBlank String password,
            @NotBlank String phone,
            String cnic,
            String licenseNumber,
            LocalDate licenseExpiry,
            LocalDate dateOfBirth,
            String address
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    @PostMapping("/register")
    public Map<String, Object> register(@Valid @RequestBody RegisterRequest req) {
        return authService.registerCustomer(
                req.fullName(), req.email(), req.password(), req.phone(),
                req.cnic(), req.licenseNumber(), req.licenseExpiry(),
                req.dateOfBirth(), req.address());
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req.email(), req.password());
    }

    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal UserPrincipal principal) {
        User u = principal.getUser();
        return Map.of(
                "id", u.getId(),
                "fullName", u.getFullName(),
                "email", u.getEmail(),
                "phone", u.getPhone(),
                "role", u.getRole().name(),
                "verificationStatus", u.getVerificationStatus().name(),
                "blacklisted", u.isBlacklisted(),
                "summary", u.getActorSummary()
        );
    }
}

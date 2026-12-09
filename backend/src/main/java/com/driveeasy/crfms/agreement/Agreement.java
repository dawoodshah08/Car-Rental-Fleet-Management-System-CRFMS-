package com.driveeasy.crfms.agreement;

import com.driveeasy.crfms.booking.Booking;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Digital rental agreement accepted via OTP / e-sign timestamp during pickup.
 */
@Entity
@Table(name = "agreements")
public class Agreement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @Column(nullable = false, length = 30)
    private String termsVersion = "v2026.1";

    @Column(nullable = false, length = 10)
    private String otpCode;

    @Column(nullable = false)
    private boolean signedByCustomer = false;

    private LocalDateTime signedAt;

    @Column(length = 128)
    private String eSignHash;

    public Agreement() {}

    public Agreement(Booking booking, String otpCode) {
        this.booking = booking;
        this.otpCode = otpCode;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }

    public String getTermsVersion() { return termsVersion; }
    public void setTermsVersion(String termsVersion) { this.termsVersion = termsVersion; }

    public String getOtpCode() { return otpCode; }
    public void setOtpCode(String otpCode) { this.otpCode = otpCode; }

    public boolean isSignedByCustomer() { return signedByCustomer; }
    public void setSignedByCustomer(boolean signedByCustomer) { this.signedByCustomer = signedByCustomer; }

    public LocalDateTime getSignedAt() { return signedAt; }
    public void setSignedAt(LocalDateTime signedAt) { this.signedAt = signedAt; }

    public String getESignHash() { return eSignHash; }
    public void setESignHash(String eSignHash) { this.eSignHash = eSignHash; }
}

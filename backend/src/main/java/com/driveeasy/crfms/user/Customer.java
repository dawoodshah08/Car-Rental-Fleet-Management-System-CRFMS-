package com.driveeasy.crfms.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.Period;

/**
 * Customer actor who searches vehicles, submits KYC documents (CNIC & Driving License),
 * creates bookings, accepts digital agreements, and submits feedback.
 */
@Entity
@Table(name = "customers")
public class Customer extends User {

    @Column(length = 25)
    private String cnic;

    @Column(length = 40)
    private String licenseNumber;

    private LocalDate licenseExpiry;

    private LocalDate dateOfBirth;

    @Column(length = 255)
    private String address;

    @Column(length = 500)
    private String cnicImageUrl;

    @Column(length = 500)
    private String licenseImageUrl;

    @Column(length = 255)
    private String verificationNotes;

    public Customer() {
        setRole(Role.CUSTOMER);
    }

    public Customer(String fullName, String email, String passwordHash, String phone,
                    String cnic, String licenseNumber, LocalDate licenseExpiry,
                    LocalDate dateOfBirth, String address) {
        super(fullName, email, passwordHash, phone, Role.CUSTOMER);
        this.cnic = cnic;
        this.licenseNumber = licenseNumber;
        this.licenseExpiry = licenseExpiry;
        this.dateOfBirth = dateOfBirth;
        this.address = address;
    }

    /**
     * Business rule: Customers under 21 are blocked from self-drive rentals.
     */
    public boolean isAdultForSelfDrive() {
        if (dateOfBirth == null) return false;
        return Period.between(dateOfBirth, LocalDate.now()).getYears() >= 21;
    }

    /**
     * Business rule: Driving license must be present and not expired.
     */
    public boolean hasValidLicense() {
        return licenseNumber != null && !licenseNumber.isBlank()
                && licenseExpiry != null && !licenseExpiry.isBefore(LocalDate.now());
    }

    @Override
    public String getActorSummary() {
        return "Customer [" + getFullName() + ", Status=" + getVerificationStatus() + "]";
    }

    public String getCnic() { return cnic; }
    public void setCnic(String cnic) { this.cnic = cnic; }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

    public LocalDate getLicenseExpiry() { return licenseExpiry; }
    public void setLicenseExpiry(LocalDate licenseExpiry) { this.licenseExpiry = licenseExpiry; }

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getCnicImageUrl() { return cnicImageUrl; }
    public void setCnicImageUrl(String cnicImageUrl) { this.cnicImageUrl = cnicImageUrl; }

    public String getLicenseImageUrl() { return licenseImageUrl; }
    public void setLicenseImageUrl(String licenseImageUrl) { this.licenseImageUrl = licenseImageUrl; }

    public String getVerificationNotes() { return verificationNotes; }
    public void setVerificationNotes(String verificationNotes) { this.verificationNotes = verificationNotes; }
}

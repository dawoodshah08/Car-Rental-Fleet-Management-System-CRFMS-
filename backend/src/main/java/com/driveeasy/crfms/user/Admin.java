package com.driveeasy.crfms.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * System Administrator actor managing branches, user accounts/roles,
 * pricing policies, and organization-wide reports.
 */
@Entity
@Table(name = "admins")
public class Admin extends User {

    @Column(nullable = false, unique = true, length = 30)
    private String employeeCode;

    @Column(nullable = false)
    private boolean superAdmin = true;

    public Admin() {
        setRole(Role.ADMIN);
    }

    public Admin(String fullName, String email, String passwordHash, String phone,
                 String employeeCode, boolean superAdmin) {
        super(fullName, email, passwordHash, phone, Role.ADMIN);
        setVerificationStatus(VerificationStatus.VERIFIED);
        this.employeeCode = employeeCode;
        this.superAdmin = superAdmin;
    }

    @Override
    public String getActorSummary() {
        return "Admin [" + employeeCode + ", Super=" + superAdmin + "]";
    }

    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }

    public boolean isSuperAdmin() { return superAdmin; }
    public void setSuperAdmin(boolean superAdmin) { this.superAdmin = superAdmin; }
}

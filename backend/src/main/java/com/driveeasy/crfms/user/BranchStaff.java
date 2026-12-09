package com.driveeasy.crfms.user;

import com.driveeasy.crfms.branch.Branch;
import jakarta.persistence.*;

/**
 * Branch Staff actor responsible for customer KYC verification, pickup/return inspections,
 * driver assignment, and complaint resolution at an assigned branch.
 */
@Entity
@Table(name = "branch_staff")
public class BranchStaff extends User {

    @Column(nullable = false, unique = true, length = 30)
    private String employeeCode;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "branch_id")
    private Branch assignedBranch;

    public BranchStaff() {
        setRole(Role.BRANCH_STAFF);
    }

    public BranchStaff(String fullName, String email, String passwordHash, String phone,
                       String employeeCode, Branch assignedBranch) {
        super(fullName, email, passwordHash, phone, Role.BRANCH_STAFF);
        setVerificationStatus(VerificationStatus.VERIFIED);
        this.employeeCode = employeeCode;
        this.assignedBranch = assignedBranch;
    }

    @Override
    public String getActorSummary() {
        return "BranchStaff [" + employeeCode + " @ " + (assignedBranch != null ? assignedBranch.getName() : "Unassigned") + "]";
    }

    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }

    public Branch getAssignedBranch() { return assignedBranch; }
    public void setAssignedBranch(Branch assignedBranch) { this.assignedBranch = assignedBranch; }
}

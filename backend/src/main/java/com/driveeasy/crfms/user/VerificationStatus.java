package com.driveeasy.crfms.user;

/**
 * Verification lifecycle for customers submitting CNIC and driving license documents.
 */
public enum VerificationStatus {
    UNVERIFIED,
    PENDING,
    VERIFIED,
    REJECTED
}

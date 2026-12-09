package com.driveeasy.crfms;

import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.user.Customer;
import com.driveeasy.crfms.user.User;
import com.driveeasy.crfms.vehicle.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class CrfmsPolymorphismAndRulesTest {

    @Test
    void testPolymorphicCalculateRentAcrossAllCategories() {
        Branch b = new Branch("Peshawar", "Peshawar", "Univ Rd", "091-111", new BigDecimal("500"), new BigDecimal("2500"));

        Vehicle eco = new Economy("E-1", "Suzuki", "Alto", 2024, b, new BigDecimal("4000"), new BigDecimal("15000"), TransmissionType.MANUAL, 4, FuelType.PETROL, 1000, "", true);
        // 5 days * 4000 * 0.95 = 19000.00
        assertEquals(new BigDecimal("19000.00"), eco.calculateRent(5, false));

        Vehicle sedan = new Sedan("S-1", "Honda", "Civic", 2024, b, new BigDecimal("7000"), new BigDecimal("20000"), TransmissionType.AUTOMATIC, 5, FuelType.PETROL, 1000, "", 470, true);
        // 2 days * (7000 + 300) = 14600.00
        assertEquals(new BigDecimal("14600.00"), sedan.calculateRent(2, false));

        Vehicle suv = new SUV("U-1", "Toyota", "Fortuner", 2024, b, new BigDecimal("10000"), new BigDecimal("35000"), TransmissionType.AUTOMATIC, 7, FuelType.DIESEL, 1000, "", true, 220);
        // 2 days * 10000 * 1.12 = 22400.00
        assertEquals(new BigDecimal("22400.00"), suv.calculateRent(2, false));

        Vehicle lux = new Luxury("L-1", "Mercedes", "E200", 2024, b, new BigDecimal("20000"), new BigDecimal("60000"), TransmissionType.AUTOMATIC, 5, FuelType.HYBRID, 1000, "", false, "VIP");
        // 1 day * 20000 * 1.25 + 1500 = 26500.00
        assertEquals(new BigDecimal("26500.00"), lux.calculateRent(1, false));

        Vehicle van = new Van("V-1", "Toyota", "HiAce", 2024, b, new BigDecimal("9000"), new BigDecimal("25000"), TransmissionType.MANUAL, 12, FuelType.DIESEL, 1000, "", 1000, 2);
        // 2 days * (9000 + 800) = 19600.00
        assertEquals(new BigDecimal("19600.00"), van.calculateRent(2, false));
    }

    @Test
    void testCustomerSelfDriveAndLockoutRules() {
        Customer underage = new Customer("Ali", "ali@test.com", "hash", "0300", "17301", "DL-1", LocalDate.now().plusYears(1), LocalDate.now().minusYears(19), "Peshawar");
        assertFalse(underage.isAdultForSelfDrive());
        assertTrue(underage.hasValidLicense());

        for (int i = 0; i < User.MAX_FAILED_ATTEMPTS; i++) {
            underage.recordFailedLogin();
        }
        assertTrue(underage.isAccountLocked());
        assertFalse(underage.canAuthenticate());
    }
}

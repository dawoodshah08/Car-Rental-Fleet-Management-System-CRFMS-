# DriveEasy Rentals — Car Rental & Fleet Management System (CRFMS)

**Author:** Dawood Shah (Roll No. `25P-0571`)  
**Institution:** FAST NUCES Peshawar — `BCS-3A`  
**Stack:** Java 21 + Spring Boot 3.4 (Web, Data JPA, Security, Validation) · React (Vite + Bootstrap 5) · MySQL 8+ (`driveeasy_crfms`)
- #Walkthrough Video demo link
- https://drive.google.com/file/d/1F0g7-ObkjwdL0owrRJDdIB-WSqA914_D/view
---

## 1. Architecture & OOP / SOLID Alignment (Assignments 1–3)

- **Abstraction, Inheritance & Polymorphism:**
  - Abstract `User` (`JOINED` JPA inheritance) extended by `Customer`, `BranchStaff`, `Driver`, `FleetManager`, and `Admin`, encapsulating account lockout (`MAX_FAILED_ATTEMPTS = 5`), verification status, and blacklisting.
  - Abstract `Vehicle` (`JOINED` JPA inheritance) extended by `Economy`, `Sedan`, `SUV`, `Luxury`, and `Van`, implementing polymorphic `calculateRent(days, withDriver)` with category-specific discounts, surcharges, and driver fees.
- **Modularity, High Cohesion & Low Coupling:**
  - Clean domain packages: `user`, `vehicle`, `branch`, `booking`, `rental`, `agreement`, `payment`, `inspection`, `maintenance`, `gps`, `notification`, `feedback`, `reporting`, `security`, `config`.
  - Focused single-responsibility services: `AuthService`, `CustomerVerificationService`, `VehicleSearchService`, `VehicleManagementService`, `BookingService`, `DriverAssignmentService`, `InspectionBillingService`, `MaintenanceService`, `NotificationService`, `FeedbackService`, `ReportExportService`.
  - `Booking` associates cleanly with `Customer`, `Vehicle`, `Branch`, `Agreement`, `Payment`, `Rental`, and `DriverAssignment` without coupling to `MaintenanceRecord` or `GPSDevice` (which attach to `Vehicle`) or `Inspection` (which belongs to `Rental`).

---

## 2. Startup Commands

### Step 1: MySQL Database (`driveeasy_crfms`)
Ensure MySQL 8+ is running on `localhost:3306`. You can create the schema manually or let `createDatabaseIfNotExist=true` create it automatically:
```sql
CREATE DATABASE IF NOT EXISTS driveeasy_crfms;
```
Update `backend/src/main/resources/application.yml` (`spring.datasource.username` and `spring.datasource.password`) or set environment variables `DB_USER` and `DB_PASS`.

### Step 2: Spring Boot Backend (`http://localhost:8080`)
From `d:\WebProjects\backend`:
```powershell
.\mvnw.cmd spring-boot:run
```
*(Hibernate `ddl-auto: update` creates all tables and `DataSeeder` seeds branches, pricing policies, all 5 roles, 8 vehicles across all 5 categories, GPS devices, maintenance records, bookings, rentals, notifications, and feedback on first startup.)*

### Step 3: React Vite Frontend (`http://localhost:5173`)
From `d:\WebProjects\frontend`:
```powershell
npm install
npm run dev
```

---

## 3. Seeded Demo Accounts (Password: `password123`)

| Role | Email | Notes |
| :--- | :--- | :--- |
| **Customer (Verified)** | `dawood@student.nu.edu.pk` | Adult (>=21), verified KYC, ready to book; OTP `123456` for `DE-DEMO3003` |
| **Customer (Pending)** | `sara.ali@example.com` | Pending KYC review by Branch Staff |
| **Customer (Under 21)** | `underage@example.com` | 19 yrs old — demonstrates self-drive under-21 block |
| **Branch Staff** | `staff.peshawar@driveeasy.pk` | Peshawar Main branch |
| **Driver** | `driver.khan@driveeasy.pk` | Assigned trips & status updates |
| **Fleet Manager** | `fleet@driveeasy.pk` | Fleet CRUD, transfers, maintenance, GPS, analytics |
| **Admin** | `admin@driveeasy.pk` | Branches, pricing policies, users/unlock, reports |

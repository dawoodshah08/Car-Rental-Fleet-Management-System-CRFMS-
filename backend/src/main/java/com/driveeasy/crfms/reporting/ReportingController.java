package com.driveeasy.crfms.reporting;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportingController {

    private final ReportExportService reportExportService;

    public ReportingController(ReportExportService reportExportService) {
        this.reportExportService = reportExportService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('ADMIN', 'FLEET_MANAGER', 'BRANCH_STAFF')")
    public Map<String, Object> getDashboard() {
        return reportExportService.getDashboardAnalytics();
    }

    @GetMapping(value = "/export/bookings.csv", produces = "text/csv")
    @PreAuthorize("hasAnyRole('ADMIN', 'FLEET_MANAGER')")
    public ResponseEntity<String> exportBookingsCsv() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=driveeasy-bookings-report.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(reportExportService.exportBookingsCsv());
    }

    @GetMapping(value = "/rentals/{id}/invoice", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> getPrintableInvoice(@PathVariable Long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(reportExportService.generatePrintableInvoiceHtml(id));
    }
}

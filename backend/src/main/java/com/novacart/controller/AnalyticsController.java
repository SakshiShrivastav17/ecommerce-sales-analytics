package com.novacart.controller;

import com.novacart.dto.AnalyticsDtos.AnalyticsDashboardDto;
import com.novacart.service.AnalyticsService;
import com.novacart.service.ExcelExportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/api/analytics")
@PreAuthorize("hasRole('ADMIN')")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final ExcelExportService excelExportService;

    public AnalyticsController(AnalyticsService analyticsService, ExcelExportService excelExportService) {
        this.analyticsService = analyticsService;
        this.excelExportService = excelExportService;
    }

    @GetMapping("/dashboard")
    public AnalyticsDashboardDto getDashboard() {
        return analyticsService.getFullDashboard();
    }

    @GetMapping("/export/excel")
    public ResponseEntity<byte[]> exportExcel() throws IOException {
        AnalyticsDashboardDto data = analyticsService.getFullDashboard();
        byte[] bytes = excelExportService.generateAnalyticsWorkbook(data);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"novacart-sales-customer-analytics.xlsx\"")
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .body(bytes);
    }
}

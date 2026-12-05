package tn.vulntrack.report_service.dto;

import java.time.Instant;
import java.util.Map;

import tn.vulntrack.report_service.model.Report;

public record ReportResponse(
        String id,
        String assetId,
        Instant generatedAt,
        Map<String, Integer> countsBySeverity,
        int openTickets) {

    public static ReportResponse from(Report report) {
        return new ReportResponse(
                report.getId(),
                report.getAssetId(),
                report.getGeneratedAt(),
                report.getCountsBySeverity(),
                report.getOpenTickets()
        );
    }
}
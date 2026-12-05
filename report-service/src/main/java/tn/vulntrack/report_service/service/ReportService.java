package tn.vulntrack.report_service.service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import tn.vulntrack.report_service.client.VulnerabilityGateway;
import tn.vulntrack.report_service.client.VulnerabilitySummary;
import tn.vulntrack.report_service.exception.ReportNotFoundException;
import tn.vulntrack.report_service.model.Report;
import tn.vulntrack.report_service.model.Severity;
import tn.vulntrack.report_service.repository.ReportRepository;

@Service
public class ReportService {

    private final ReportRepository repository;
    private final VulnerabilityGateway vulnerabilityClient;

    public ReportService(ReportRepository repository, VulnerabilityGateway vulnerabilityClient) {
        this.repository = repository;
        this.vulnerabilityClient = vulnerabilityClient;
    }

    public Report create(String assetId) {
        List<VulnerabilitySummary> vulnerabilities = vulnerabilityClient.findByAssetId(assetId);

        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Severity severity : Severity.values()) {
            counts.put(severity.name(), 0);
        }

        int openTickets = 0;

        for (VulnerabilitySummary v : vulnerabilities) {
            counts.computeIfPresent(v.severity(), (key, total) -> total + 1);

            // D17 : un ticket ouvert = ticket crÃ©Ã© sur une faille encore OPEN
            if ("CREATED".equals(v.ticketStatus()) && "OPEN".equals(v.status())) {
                openTickets++;
            }
        }

        Report report = new Report();
        report.setId(UUID.randomUUID().toString());
        report.setAssetId(assetId);
        report.setGeneratedAt(Instant.now());
        report.setCountsBySeverity(counts);
        report.setOpenTickets(openTickets);

        return repository.save(report);
    }

    public Report getById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ReportNotFoundException(id));
    }

    public List<Report> list(String assetId) {
        if (assetId == null || assetId.isBlank()) {
            return repository.findAllByOrderByGeneratedAtDesc();
        }

        return repository.findByAssetIdOrderByGeneratedAtDesc(assetId);
    }
}
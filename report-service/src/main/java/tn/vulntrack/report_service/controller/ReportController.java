package tn.vulntrack.report_service.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import tn.vulntrack.report_service.dto.CreateReportRequest;
import tn.vulntrack.report_service.dto.ReportResponse;
import tn.vulntrack.report_service.model.Report;
import tn.vulntrack.report_service.service.ReportService;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ReportResponse> create(
            @Valid @RequestBody CreateReportRequest request) {

        Report report = service.create(request.assetId());

        return ResponseEntity.created(
                URI.create("/api/v1/reports/" + report.getId())
        ).body(ReportResponse.from(report));
    }

    @GetMapping("/{id}")
    public ReportResponse get(@PathVariable String id) {
        return ReportResponse.from(service.getById(id));
    }

    @GetMapping
    public List<ReportResponse> list(
            @RequestParam(required = false) String assetId) {

        return service.list(assetId)
                .stream()
                .map(ReportResponse::from)
                .toList();
    }
}
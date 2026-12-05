package tn.vulntrack.report_service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import tn.vulntrack.report_service.client.VulnerabilityGateway;
import tn.vulntrack.report_service.client.VulnerabilitySummary;
import tn.vulntrack.report_service.exception.ReportNotFoundException;
import tn.vulntrack.report_service.exception.VulnerabilityServiceUnavailableException;
import tn.vulntrack.report_service.model.Report;
import tn.vulntrack.report_service.repository.ReportRepository;
import tn.vulntrack.report_service.service.ReportService;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    private static final String ASSET = "880c7a9c-279b-434d-bcdf-3dee608afa8b";

    @Mock
    ReportRepository repository;

    @Mock
    VulnerabilityGateway client;

    @InjectMocks
    ReportService service;

    @Test
    void createCountsBySeverityAndOpenTickets() {
        when(client.findByAssetId(ASSET)).thenReturn(List.of(
                new VulnerabilitySummary("CRITICAL", "OPEN", "CREATED"),
                new VulnerabilitySummary("CRITICAL", "OPEN", "PENDING"),
                new VulnerabilitySummary("MEDIUM", "OPEN", "NONE"),
                new VulnerabilitySummary("HIGH", "FIXED", "CREATED")));
        when(repository.save(any(Report.class))).thenAnswer(i -> i.getArgument(0));

        Report report = service.create(ASSET);

        assertThat(report.getAssetId()).isEqualTo(ASSET);
        assertThat(report.getCountsBySeverity())
                .containsEntry("LOW", 0)
                .containsEntry("MEDIUM", 1)
                .containsEntry("HIGH", 1)
                .containsEntry("CRITICAL", 2);
        // seule la faille CRITICAL OPEN avec ticket CREATED compte
        assertThat(report.getOpenTickets()).isEqualTo(1);
        assertThat(report.getId()).isNotBlank();
        assertThat(report.getGeneratedAt()).isNotNull();
    }

    @Test
    void createWithNoVulnerabilitiesGivesZeros() {
        when(client.findByAssetId(ASSET)).thenReturn(List.of());
        when(repository.save(any(Report.class))).thenAnswer(i -> i.getArgument(0));

        Report report = service.create(ASSET);

        assertThat(report.getCountsBySeverity().values()).containsOnly(0);
        assertThat(report.getCountsBySeverity()).hasSize(4);
        assertThat(report.getOpenTickets()).isZero();
    }

    @Test
    void getByIdUnknownThrowsNotFound() {
        when(repository.findById("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById("nope"))
                .isInstanceOf(ReportNotFoundException.class);
    }

    @Test
    void createDoesNotSaveWhenVulnerabilityServiceIsDown() {
        when(client.findByAssetId(ASSET))
                .thenThrow(new VulnerabilityServiceUnavailableException());

        assertThatThrownBy(() -> service.create(ASSET))
                .isInstanceOf(VulnerabilityServiceUnavailableException.class);
        verify(repository, never()).save(any());
    }
}
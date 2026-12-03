package tn.vulntrack.asset_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import tn.vulntrack.asset_service.client.ScanClient;
import tn.vulntrack.asset_service.client.StartedScan;
import tn.vulntrack.asset_service.client.VulnerabilityClient;
import tn.vulntrack.asset_service.exception.AssetNotFoundException;
import tn.vulntrack.asset_service.exception.ImportUnavailableException;
import tn.vulntrack.asset_service.exception.ScanUnavailableException;
import tn.vulntrack.asset_service.model.Asset;

@ExtendWith(MockitoExtension.class)
class ScanLaunchServiceTest {

    @Mock
    AssetService assetService;

    @Mock
    ScanClient scanClient;

    @Mock
    VulnerabilityClient vulnerabilityClient;

    @InjectMocks
    ScanLaunchService service;

    Asset asset;

    @BeforeEach
    void setUp() {
        asset = new Asset();
        ReflectionTestUtils.setField(asset, "id", "asset-1");
        asset.setName("web-server-01");
        asset.setType("SERVER");
        asset.setAddress("10.0.0.12");
    }

    @Test
    void launch_startsTheScanThenRequestsTheImport() {
        when(assetService.getById("asset-1")).thenReturn(asset);
        when(scanClient.startScan("asset-1", "web-server-01", "SERVER"))
                .thenReturn(new StartedScan("SCAN-1", "RUNNING"));

        ScanLaunch launch = service.launch("asset-1");

        assertThat(launch).isEqualTo(new ScanLaunch("SCAN-1", "RUNNING"));
        InOrder order = inOrder(scanClient, vulnerabilityClient);
        order.verify(scanClient).startScan("asset-1", "web-server-01", "SERVER");
        order.verify(vulnerabilityClient).requestImport("SCAN-1", "asset-1", "web-server-01");
    }

    @Test
    void launch_unknownAsset_callsNoOtherService() {
        when(assetService.getById("unknown"))
                .thenThrow(new AssetNotFoundException("unknown"));

        assertThatThrownBy(() -> service.launch("unknown"))
                .isInstanceOf(AssetNotFoundException.class);

        verifyNoInteractions(scanClient, vulnerabilityClient);
    }

    @Test
    void launch_scanServiceDown_doesNotRequestTheImport() {
        when(assetService.getById("asset-1")).thenReturn(asset);
        when(scanClient.startScan(any(), any(), any()))
                .thenThrow(new ScanUnavailableException("down", null));

        assertThatThrownBy(() -> service.launch("asset-1"))
                .isInstanceOf(ScanUnavailableException.class);

        verify(vulnerabilityClient, never()).requestImport(any(), any(), any());
    }

    @Test
    void launch_vulnerabilityServiceDown_reportsTheStartedScan() {
        when(assetService.getById("asset-1")).thenReturn(asset);
        when(scanClient.startScan(any(), any(), any()))
                .thenReturn(new StartedScan("SCAN-1", "RUNNING"));
        doThrow(new ImportUnavailableException("SCAN-1", null))
                .when(vulnerabilityClient).requestImport("SCAN-1", "asset-1", "web-server-01");

        assertThatThrownBy(() -> service.launch("asset-1"))
                .isInstanceOfSatisfying(ImportUnavailableException.class,
                        e -> assertThat(e.getScanId()).isEqualTo("SCAN-1"));
    }
}
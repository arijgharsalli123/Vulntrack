package tn.vulntrack.asset_service.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import tn.vulntrack.asset_service.client.ScanClient;
import tn.vulntrack.asset_service.client.StartedScan;
import tn.vulntrack.asset_service.client.VulnerabilityClient;
import tn.vulntrack.asset_service.model.Asset;

@Service
public class ScanLaunchService {

    private static final Logger log = LoggerFactory.getLogger(ScanLaunchService.class);

    private final AssetService assetService;
    private final ScanClient scanClient;
    private final VulnerabilityClient vulnerabilityClient;

    public ScanLaunchService(
            AssetService assetService,
            ScanClient scanClient,
            VulnerabilityClient vulnerabilityClient) {
        this.assetService = assetService;
        this.scanClient = scanClient;
        this.vulnerabilityClient = vulnerabilityClient;
    }

    public ScanLaunch launch(String assetId) {
        Asset asset = assetService.getById(assetId);

        StartedScan scan = scanClient.startScan(
                asset.getId(),
                asset.getName(),
                asset.getType());

        log.info("Scan {} started for asset {}", scan.scanId(), asset.getId());

        vulnerabilityClient.requestImport(scan.scanId(), asset.getId(), asset.getName());

        return new ScanLaunch(scan.scanId(), scan.status());
    }
}
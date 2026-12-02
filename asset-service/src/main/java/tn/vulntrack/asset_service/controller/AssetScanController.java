package tn.vulntrack.asset_service.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tn.vulntrack.asset_service.dto.ScanLaunchResponse;
import tn.vulntrack.asset_service.service.ScanLaunch;
import tn.vulntrack.asset_service.service.ScanLaunchService;

@RestController
@RequestMapping("/api/v1/assets/{assetId}/scans")
public class AssetScanController {

    private final ScanLaunchService service;

    public AssetScanController(ScanLaunchService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ScanLaunchResponse> start(
            @PathVariable("assetId") String assetId) {

        ScanLaunch launch = service.launch(assetId);

        return ResponseEntity.accepted().body(
                new ScanLaunchResponse(launch.scanId(), launch.status()));
    }
}
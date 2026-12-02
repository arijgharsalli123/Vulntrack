package tn.vulntrack.asset_service.client;

import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Component;

import io.grpc.StatusRuntimeException;
import tn.vulntrack.asset_service.exception.ScanUnavailableException;
import tn.vulntrack.scan.v1.ScanServiceGrpc;
import tn.vulntrack.scan.v1.StartScanRequest;
import tn.vulntrack.scan.v1.StartScanResponse;

@Component
public class ScanClient {

    private final ScanServiceGrpc.ScanServiceBlockingStub stub;
    private final long deadlineSeconds;

    public ScanClient(
            GrpcChannelFactory channels,
            @Value("${scan.client.deadline-seconds:5}") long deadlineSeconds) {
        this.stub = ScanServiceGrpc.newBlockingStub(channels.createChannel("scan"));
        this.deadlineSeconds = deadlineSeconds;
    }

    public StartedScan startScan(String assetId, String assetName, String assetType) {
        try {
            StartScanResponse response = stub
                    .withDeadlineAfter(deadlineSeconds, TimeUnit.SECONDS)
                    .startScan(StartScanRequest.newBuilder()
                            .setAssetId(assetId)
                            .setAssetName(assetName)
                            .setAssetType(assetType)
                            .build());

            return new StartedScan(
                    response.getScanId(),
                    response.getStatus().name());

        } catch (StatusRuntimeException e) {
            throw new ScanUnavailableException(
                    "scan-service call failed with status " + e.getStatus().getCode(),
                    e);
        }
    }
}
package tn.vulntrack.asset_service.dto;

import java.time.OffsetDateTime;

import tn.vulntrack.asset_service.model.Asset;

public record AssetResponse(String id, String name, String type, String address, OffsetDateTime createdAt) {

    public static AssetResponse from(Asset asset) {
        return new AssetResponse(
                asset.getId(),
                asset.getName(),
                asset.getType(),
                asset.getAddress(),
                asset.getCreatedAt());
    }
}
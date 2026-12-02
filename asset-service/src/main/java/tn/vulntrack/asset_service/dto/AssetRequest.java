package tn.vulntrack.asset_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.vulntrack.asset_service.model.AssetType;

public record AssetRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull AssetType type,
        @NotBlank @Size(max = 255) String address) {
}
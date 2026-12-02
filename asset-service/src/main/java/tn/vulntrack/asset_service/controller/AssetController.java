package tn.vulntrack.asset_service.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import tn.vulntrack.asset_service.dto.AssetRequest;
import tn.vulntrack.asset_service.dto.AssetResponse;
import tn.vulntrack.asset_service.model.Asset;
import tn.vulntrack.asset_service.service.AssetService;

@RestController
@RequestMapping("/api/v1/assets")
public class AssetController {

    private final AssetService service;

    public AssetController(AssetService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AssetResponse> create(@Valid @RequestBody AssetRequest request) {
        Asset asset = service.create(request.name(), request.type(), request.address());
        return ResponseEntity.created(URI.create("/api/v1/assets/" + asset.getId()))
                .body(AssetResponse.from(asset));
    }

    @GetMapping
    public List<AssetResponse> list() {
        return service.list().stream().map(AssetResponse::from).toList();
    }

    @GetMapping("/{id}")
    public AssetResponse get(@PathVariable("id") String id) {
        return AssetResponse.from(service.getById(id));
    }

    @PutMapping("/{id}")
    public AssetResponse update(@PathVariable("id") String id, @Valid @RequestBody AssetRequest request) {
        return AssetResponse.from(service.update(id, request.name(), request.type(), request.address()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
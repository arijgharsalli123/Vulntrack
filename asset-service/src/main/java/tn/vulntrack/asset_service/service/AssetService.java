package tn.vulntrack.asset_service.service;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import tn.vulntrack.asset_service.exception.AssetNotFoundException;
import tn.vulntrack.asset_service.exception.DuplicateAssetException;
import tn.vulntrack.asset_service.model.Asset;
import tn.vulntrack.asset_service.model.AssetType;
import tn.vulntrack.asset_service.repository.AssetRepository;

@Service
public class AssetService {

    private final AssetRepository repository;

    public AssetService(AssetRepository repository) {
        this.repository = repository;
    }

    public Asset create(String name, AssetType type, String address) {
        String cleanName = name.trim();

        if (repository.existsByName(cleanName)) {
            throw new DuplicateAssetException(cleanName);
        }

        Asset asset = new Asset();
        asset.setName(cleanName);
        asset.setType(type.name());
        asset.setAddress(address.trim());
        asset.setCreatedAt(OffsetDateTime.now());

        return save(asset);
    }

    public List<Asset> list() {
        return repository.findAll(
            Sort.by(Sort.Direction.DESC, "createdAt")
        );
    }

    public Asset getById(String id) {
        return repository.findById(id)
            .orElseThrow(() -> new AssetNotFoundException(id));
    }

    public Asset update(String id, String name, AssetType type, String address) {
        Asset asset = getById(id);
        String cleanName = name.trim();

        if (repository.existsByNameAndIdNot(cleanName, id)) {
            throw new DuplicateAssetException(cleanName);
        }

        asset.setName(cleanName);
        asset.setType(type.name());
        asset.setAddress(address.trim());

        return save(asset);
    }

    public void delete(String id) {
        repository.delete(getById(id));
    }

    private Asset save(Asset asset) {
        try {
            return repository.saveAndFlush(asset);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateAssetException(asset.getName());
        }
    }
}

package tn.vulntrack.asset_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.vulntrack.asset_service.model.Asset;

public interface AssetRepository extends JpaRepository<Asset, String> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, String id);
}

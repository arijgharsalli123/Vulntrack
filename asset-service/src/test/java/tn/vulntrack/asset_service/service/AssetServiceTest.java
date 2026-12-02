package tn.vulntrack.asset_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import tn.vulntrack.asset_service.exception.AssetNotFoundException;
import tn.vulntrack.asset_service.exception.DuplicateAssetException;
import tn.vulntrack.asset_service.model.Asset;
import tn.vulntrack.asset_service.model.AssetType;
import tn.vulntrack.asset_service.repository.AssetRepository;

@ExtendWith(MockitoExtension.class)
class AssetServiceTest {

    @Mock
    AssetRepository repository;

    @InjectMocks
    AssetService service;

    private static Asset existingAsset() {
        Asset asset = new Asset();
        asset.setName("web-server-01");
        asset.setType("SERVER");
        asset.setAddress("10.0.0.12");
        asset.setCreatedAt(OffsetDateTime.now().minusDays(1));
        return asset;
    }

    @Test
    void create_setsFieldsAndCreationDate() {
        when(repository.existsByName("web-server-01")).thenReturn(false);
        when(repository.saveAndFlush(any(Asset.class))).thenAnswer(inv -> inv.getArgument(0));

        Asset asset = service.create("web-server-01", AssetType.SERVER, "10.0.0.12");

        assertThat(asset.getName()).isEqualTo("web-server-01");
        assertThat(asset.getType()).isEqualTo("SERVER");
        assertThat(asset.getAddress()).isEqualTo("10.0.0.12");
        assertThat(asset.getCreatedAt()).isNotNull();
    }

    @Test
    void create_trimsTheName() {
        when(repository.existsByName("web-server-01")).thenReturn(false);
        when(repository.saveAndFlush(any(Asset.class))).thenAnswer(inv -> inv.getArgument(0));

        Asset asset = service.create("  web-server-01  ", AssetType.SERVER, " 10.0.0.12 ");

        assertThat(asset.getName()).isEqualTo("web-server-01");
        assertThat(asset.getAddress()).isEqualTo("10.0.0.12");
    }

    @Test
    void create_duplicateName_isRejected() {
        when(repository.existsByName("web-server-01")).thenReturn(true);

        assertThatThrownBy(() -> service.create("web-server-01", AssetType.SERVER, "10.0.0.12"))
                .isInstanceOf(DuplicateAssetException.class);
        verify(repository, never()).saveAndFlush(any(Asset.class));
    }

    @Test
    void create_whenUniqueConstraintFires_isReportedAsDuplicate() {
        when(repository.existsByName("web-server-01")).thenReturn(false);
        when(repository.saveAndFlush(any(Asset.class)))
                .thenThrow(new DataIntegrityViolationException("unique violation"));

        assertThatThrownBy(() -> service.create("web-server-01", AssetType.SERVER, "10.0.0.12"))
                .isInstanceOf(DuplicateAssetException.class);
    }

    @Test
    void getById_unknown_throwsNotFound() {
        when(repository.findById("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById("unknown"))
                .isInstanceOf(AssetNotFoundException.class);
    }

    @Test
    void update_changesFieldsAndKeepsCreationDate() {
        Asset asset = existingAsset();
        OffsetDateTime createdAt = asset.getCreatedAt();
        when(repository.findById("a1")).thenReturn(Optional.of(asset));
        when(repository.existsByNameAndIdNot("web-app-01", "a1")).thenReturn(false);
        when(repository.saveAndFlush(any(Asset.class))).thenAnswer(inv -> inv.getArgument(0));

        Asset updated = service.update("a1", "web-app-01", AssetType.WEB_APP, "https://example.test");

        assertThat(updated.getName()).isEqualTo("web-app-01");
        assertThat(updated.getType()).isEqualTo("WEB_APP");
        assertThat(updated.getAddress()).isEqualTo("https://example.test");
        assertThat(updated.getCreatedAt()).isEqualTo(createdAt);
    }

    @Test
    void update_toAnotherAssetsName_isRejected() {
        when(repository.findById("a1")).thenReturn(Optional.of(existingAsset()));
        when(repository.existsByNameAndIdNot("db-01", "a1")).thenReturn(true);

        assertThatThrownBy(() -> service.update("a1", "db-01", AssetType.SERVER, "10.0.0.20"))
                .isInstanceOf(DuplicateAssetException.class);
        verify(repository, never()).saveAndFlush(any(Asset.class));
    }

    @Test
    void delete_unknown_throwsNotFound() {
        when(repository.findById("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete("unknown"))
                .isInstanceOf(AssetNotFoundException.class);
        verify(repository, never()).delete(any(Asset.class));
    }

    @Test
    void delete_existing_removesIt() {
        Asset asset = existingAsset();
        when(repository.findById("a1")).thenReturn(Optional.of(asset));

        service.delete("a1");

        verify(repository).delete(asset);
    }
}
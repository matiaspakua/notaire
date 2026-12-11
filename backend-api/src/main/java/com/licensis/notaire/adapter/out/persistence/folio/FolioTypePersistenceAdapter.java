package com.licensis.notaire.adapter.out.persistence.folio;

import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import com.licensis.notaire.application.port.out.folio.FolioTypeCatalogPort;
import com.licensis.notaire.application.port.out.folio.FolioTypeUsagePort;
import com.licensis.notaire.domain.folio.FolioTypeNotFoundException;
import com.licensis.notaire.domain.folio.FolioTypeReferencedException;
import com.licensis.notaire.repository.FolioRepository;

/**
 * Maps the slice JPA entity to the pure domain type (issue #1703, #2348, ADR-037).
 */
@Component
public class FolioTypePersistenceAdapter implements FolioTypeCatalogPort, FolioTypeUsagePort {

    private final FolioTypeRepository types;
    private final FolioRepository folios;

    public FolioTypePersistenceAdapter(FolioTypeRepository types, FolioRepository folios) {
        this.types = types;
        this.folios = folios;
    }

    @Override
    public List<com.licensis.notaire.domain.folio.FolioType> findAll() {
        return types.findAll().stream().map(FolioTypePersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<com.licensis.notaire.domain.folio.FolioType> findByNameContaining(String text) {
        return types.findByNameContaining(text).stream().map(FolioTypePersistenceAdapter::toDomain).toList();
    }

    @Override
    public Optional<com.licensis.notaire.domain.folio.FolioType> findById(int id) {
        return types.findById(id).map(FolioTypePersistenceAdapter::toDomain);
    }

    @Override
    public com.licensis.notaire.domain.folio.FolioType save(com.licensis.notaire.domain.folio.FolioType type) {
        FolioType entity = type.id() == null
                ? new FolioType()
                : types.findById(type.id()).orElseThrow(() -> new FolioTypeNotFoundException(type.id()));
        entity.setName(type.name());
        entity.setNotes(type.notes());
        entity.setEnabled(type.enabled());
        entity.setIsAuxiliary(type.auxiliary());
        return toDomain(types.save(entity));
    }

    @Override
    public boolean deleteById(int id) {
        if (!types.existsById(id)) {
            return false;
        }
        try {
            types.deleteById(id);
            types.flush();
        } catch (DataIntegrityViolationException referenced) {
            throw new FolioTypeReferencedException(referenced);
        }
        return true;
    }

    @Override
    public boolean isUsedByFolios(int id) {
        return !folios.findByFkIdFolioTypeIdFolioType(id).isEmpty();
    }

    private static com.licensis.notaire.domain.folio.FolioType toDomain(FolioType entity) {
        return com.licensis.notaire.domain.folio.FolioType.restore(entity.getIdFolioType(), entity.getName(),
                entity.getNotes(), entity.getEnabled(), entity.isIsAuxiliary(), entity.getVersion());
    }
}

package it.collezionisti.catalog.item;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
class CatalogItemService {

    private final CatalogItemRepository repository;

    CatalogItemService(CatalogItemRepository repository) {
        this.repository = repository;
    }

    CatalogItem create(CatalogItemRequest request) {
        return repository.save(toItem(null, request));
    }

    CatalogItem findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new CatalogItemNotFoundException(id));
    }

    Page<CatalogItem> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    Page<CatalogItem> findByName(String name, Pageable pageable) {
        return repository.findByNameContainingIgnoreCase(name.strip(), pageable);
    }

    CatalogItem update(String id, CatalogItemRequest request) {
        findById(id);
        return repository.save(toItem(id, request));
    }

    void delete(String id) {
        findById(id);
        repository.deleteById(id);
    }

    private CatalogItem toItem(String id, CatalogItemRequest request) {
        return new CatalogItem(
            id,
            request.name().strip(),
            request.category(),
            request.year(),
            request.originalValue());
    }
}

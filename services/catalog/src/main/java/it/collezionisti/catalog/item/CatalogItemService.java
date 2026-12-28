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
        CatalogItem item = new CatalogItem(
            null,
            request.name().strip(),
            request.category(),
            request.year(),
            request.originalValue());
        return repository.save(item);
    }

    CatalogItem findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new CatalogItemNotFoundException(id));
    }

    Page<CatalogItem> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }
}

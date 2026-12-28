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
        checkDetails(request);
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
        checkDetails(request);
        return repository.save(toItem(id, request));
    }

    void delete(String id) {
        findById(id);
        repository.deleteById(id);
    }

    private void checkDetails(CatalogItemRequest request) {
        boolean validCoin = request.category() == Category.COIN
                && request.coin() != null
                && request.manga() == null;
        boolean validManga = request.category() == Category.MANGA
                && request.manga() != null
                && request.coin() == null;

        if (!validCoin && !validManga) {
            throw new InvalidCatalogItemException(
                    "Una moneta richiede solo il gruppo coin, un manga solo il gruppo manga");
        }
    }

    private CatalogItem toItem(String id, CatalogItemRequest request) {
        return new CatalogItem(
            id,
            request.name().strip(),
            request.category(),
            request.year(),
            request.originalValue(),
            request.coin(),
            request.manga());
    }
}

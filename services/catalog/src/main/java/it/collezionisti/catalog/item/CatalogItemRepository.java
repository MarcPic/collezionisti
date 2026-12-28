package it.collezionisti.catalog.item;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

interface CatalogItemRepository extends MongoRepository<CatalogItem, String> {

    Page<CatalogItem> findByNameContainingIgnoreCase(String name, Pageable pageable);
}

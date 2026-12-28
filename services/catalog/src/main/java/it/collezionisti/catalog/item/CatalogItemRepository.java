package it.collezionisti.catalog.item;

import org.springframework.data.mongodb.repository.MongoRepository;

interface CatalogItemRepository extends MongoRepository<CatalogItem, String> {
}

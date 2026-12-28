package it.collezionisti.catalog.item;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("items")
record CatalogItem(
    @Id String id,
    String name,
    Category category,
    Integer year,
    OriginalValue originalValue,
    CoinDetails coin,
    MangaDetails manga
) {
}

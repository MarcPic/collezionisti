package it.collezionisti.catalog.item;

record CatalogItemResponse(
    String id,
    String name,
    Category category,
    Integer year,
    OriginalValue originalValue) {

    static CatalogItemResponse from(CatalogItem item) {
        return new CatalogItemResponse(
            item.id(),
            item.name(),
            item.category(),
            item.year(),
            item.originalValue());
    }
}

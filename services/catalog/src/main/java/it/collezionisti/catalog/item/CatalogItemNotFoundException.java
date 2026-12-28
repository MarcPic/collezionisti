package it.collezionisti.catalog.item;

class CatalogItemNotFoundException extends RuntimeException {

    CatalogItemNotFoundException(String id) {
        super("Nessuna scheda con id: " + id);
    }
}
